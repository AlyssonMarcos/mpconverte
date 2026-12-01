package com.mpconverte.download;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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

    private final Map<String, DownloadJob> jobs = new ConcurrentHashMap<>();
    private final AppProperties props;
    private final YtDlpService ytDlp;
    private final ExecutorService executor;

    public DownloadService(AppProperties props, YtDlpService ytDlp) throws IOException {
        this.props = props;
        this.ytDlp = ytDlp;
        this.executor = Executors.newFixedThreadPool(Math.max(1, props.maxConcurrentDownloads()));
        Files.createDirectories(props.downloadDir());
    }

    public DownloadJob start(String url, MediaFormat format, Integer maxHeight) {
        if (format == MediaFormat.MP4 && maxHeight != null && !ALLOWED_HEIGHTS.contains(maxHeight)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Qualidade invalida");
        }
        DownloadJob job = new DownloadJob(url, format, format == MediaFormat.MP3 ? null : maxHeight);
        jobs.put(job.getId(), job);
        executor.submit(() -> process(job));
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
            boolean finished = job.getStatus() == JobStatus.DONE || job.getStatus() == JobStatus.ERROR;
            if (finished && job.getCreatedAt().isBefore(limit)) {
                deleteQuietly(jobDir(job));
                return true;
            }
            return false;
        });
    }

    private Path jobDir(DownloadJob job) {
        return props.downloadDir().resolve(job.getId());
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
