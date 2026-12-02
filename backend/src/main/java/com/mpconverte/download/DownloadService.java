package com.mpconverte.download;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.mpconverte.common.ApiException;
import com.mpconverte.config.AppProperties;
import com.mpconverte.ytdlp.YtDlpService;

import jakarta.annotation.PreDestroy;

/** Fila de downloads em memoria. Cada job baixa para sua propria pasta temporaria. */
@Service
public class DownloadService {

    private static final Logger log = LoggerFactory.getLogger(DownloadService.class);
    /** Resolucoes aceitas para MP4 (null = melhor disponivel). */
    public static final Set<Integer> ALLOWED_HEIGHTS = Set.of(360, 480, 720, 1080, 1440, 2160);
    /** Quantos jobs podem esperar na fila por worker antes de recusar novos. */
    private static final int MAX_QUEUED_PER_WORKER = 10;

    private final Map<String, DownloadJob> jobs = new ConcurrentHashMap<>();
    private final AppProperties props;
    private final YtDlpService ytDlp;
    private final ExecutorService executor;

    public DownloadService(AppProperties props, YtDlpService ytDlp) throws IOException {
        this.props = props;
        this.ytDlp = ytDlp;
        int workers = Math.max(1, props.maxConcurrentDownloads());
        // Fila limitada: sem limite, qualquer cliente poderia enfileirar jobs sem fim.
        this.executor = new ThreadPoolExecutor(workers, workers, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(workers * MAX_QUEUED_PER_WORKER));
        Files.createDirectories(props.downloadDir());
        deleteOrphanJobDirs();
    }

    public DownloadJob start(String url, MediaFormat format, Integer maxHeight) {
        if (format == MediaFormat.MP4 && maxHeight != null && !ALLOWED_HEIGHTS.contains(maxHeight)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Qualidade invalida");
        }
        DownloadJob job = new DownloadJob(url, format, format == MediaFormat.MP3 ? null : maxHeight);
        jobs.put(job.getId(), job);
        try {
            executor.submit(() -> process(job));
        } catch (RejectedExecutionException e) {
            jobs.remove(job.getId());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Servidor ocupado. Tente novamente em alguns minutos.");
        }
        return job;
    }

    public DownloadJob get(String id) {
        return Optional.ofNullable(jobs.get(id))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Download nao encontrado ou expirado"));
    }

    private void process(DownloadJob job) {
        Path dir = jobDir(job);
        try {
            Files.createDirectories(dir);
            job.setStatus(JobStatus.DOWNLOADING);
            var result = ytDlp.download(job.getUrl(), job.getFormat(), job.getMaxHeight(), dir, p -> {
                job.setProgress(p);
                // Em 100% o yt-dlp ainda junta audio/video ou converte para mp3. Se houver
                // um segundo stream (audio separado), o progresso volta a 0 e seguimos baixando.
                job.setStatus(p >= 100 ? JobStatus.PROCESSING : JobStatus.DOWNLOADING);
            });
            if (!result.success()) {
                log.warn("Download {} falhou:\n{}", job.getId(), result.output());
                job.fail("Falha ao baixar o video");
                deleteQuietly(dir);
                return;
            }
            Path file = findOutput(dir)
                    .orElseThrow(() -> new IllegalStateException("yt-dlp terminou sem gerar arquivo"));
            job.complete(file);
        } catch (ApiException e) {
            job.fail(e.getMessage());
            deleteQuietly(dir);
        } catch (Exception e) {
            log.error("Erro no download {}", job.getId(), e);
            job.fail("Erro interno ao processar o download");
            deleteQuietly(dir);
        }
    }

    private Optional<Path> findOutput(Path dir) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(Files::isRegularFile)
                    .filter(p -> !p.getFileName().toString().endsWith(".part"))
                    .max(Comparator.comparingLong(p -> p.toFile().length()));
        }
    }

    /** Remove downloads antigos (arquivo + registro). */
    @Scheduled(fixedDelayString = "PT1M")
    public void cleanup() {
        Instant limit = Instant.now().minus(props.fileTtl());
        jobs.values().removeIf(job -> {
            // O TTL conta a partir do fim do job, nao da criacao: um download longo
            // nao pode ter o arquivo apagado logo depois de ficar pronto.
            Instant finishedAt = job.getFinishedAt();
            if (job.isFinished() && finishedAt != null && finishedAt.isBefore(limit)) {
                deleteQuietly(jobDir(job));
                return true;
            }
            return false;
        });
    }

    private Path jobDir(DownloadJob job) {
        return props.downloadDir().resolve(job.getId());
    }

    /**
     * Os jobs ficam so em memoria; pastas de jobs de uma execucao anterior nunca seriam
     * limpas. Apaga apenas subpastas com nome de UUID (as criadas por este servico).
     */
    private void deleteOrphanJobDirs() throws IOException {
        try (Stream<Path> children = Files.list(props.downloadDir())) {
            children.filter(Files::isDirectory)
                    .filter(p -> isUuid(p.getFileName().toString()))
                    .forEach(DownloadService::deleteQuietly);
        }
    }

    private static boolean isUuid(String name) {
        try {
            return UUID.fromString(name).toString().equals(name);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static void deleteQuietly(Path dir) {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException e) {
            log.warn("Nao foi possivel apagar {}", dir, e);
        }
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }
}
