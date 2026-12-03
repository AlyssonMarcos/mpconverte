package com.mpconverte.download;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.mpconverte.common.ApiException;
import com.mpconverte.config.AppProperties;
import com.mpconverte.media.MediaRequest;
import com.mpconverte.ytdlp.YtDlpService;
import com.mpconverte.ytdlp.YtDlpService.DownloadResult;

import jakarta.annotation.PreDestroy;

/** Fila de downloads em memória, com um número limitado de downloads simultâneos. */
@Service
public class DownloadService {

    private static final Logger log = LoggerFactory.getLogger(DownloadService.class);
    private static final int MAX_QUEUED_PER_WORKER = 10;

    private final Map<String, DownloadJob> jobs = new ConcurrentHashMap<>();
    private final AppProperties props;
    private final YtDlpService ytDlp;
    private final DownloadStorage storage;
    private final ExecutorService executor;

    public DownloadService(AppProperties props, YtDlpService ytDlp, DownloadStorage storage) {
        this.props = props;
        this.ytDlp = ytDlp;
        this.storage = storage;
        this.executor = boundedPool(Math.max(1, props.maxConcurrentDownloads()));
    }

    public DownloadJob start(MediaRequest request) {
        ensureDiskSpace();
        DownloadJob job = new DownloadJob(request);
        jobs.put(job.getId(), job);
        try {
            executor.submit(() -> process(job));
        } catch (RejectedExecutionException e) {
            jobs.remove(job.getId());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Muitos downloads em andamento. Tente de novo em alguns minutos");
        }
        return job;
    }

    public DownloadJob get(String id) {
        return Optional.ofNullable(jobs.get(id))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "Este download expirou. Busque o vídeo e baixe de novo"));
    }

    /** O arquivo pronto para entrega. */
    public Path getReadyFile(String id) {
        DownloadJob job = get(id);
        if (job.getStatus() != JobStatus.DONE) {
            throw new ApiException(HttpStatus.CONFLICT, "O arquivo ainda não está pronto");
        }
        if (!Files.exists(job.getFile())) {
            throw new ApiException(HttpStatus.GONE, "Este download expirou. Busque o vídeo e baixe de novo");
        }
        return job.getFile();
    }

    /** Remove jobs terminados há mais de FILE_TTL, junto com os arquivos. */
    @Scheduled(fixedDelayString = "PT1M")
    public void removeExpiredJobs() {
        Instant expiredBefore = Instant.now().minus(props.fileTtl());
        jobs.values().removeIf(job -> {
            if (!job.isFinishedBefore(expiredBefore)) {
                return false;
            }
            storage.delete(job.getId());
            return true;
        });
    }

    private void process(DownloadJob job) {
        try {
            job.complete(download(job));
        } catch (ApiException e) {
            failAndCleanUp(job, e.getMessage());
        } catch (Exception e) {
            log.error("Erro no download {}", job.getId(), e);
            failAndCleanUp(job, "Erro interno ao processar o download");
        }
    }

    private Path download(DownloadJob job) throws IOException {
        // De novo aqui: enquanto o job esperava na fila, outros downloads podem ter ocupado o disco.
        ensureDiskSpace();
        Path dir = storage.createJobDir(job.getId());
        job.markDownloading();
        DownloadResult result = ytDlp.download(job.getRequest(), dir, job::reportProgress);
        if (!result.success()) {
            log.warn("Download {} falhou:\n{}", job.getId(), result.output());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Não foi possível baixar este vídeo. Tente outra qualidade ou outro vídeo");
        }
        return storage.findOutput(job.getId())
                .orElseThrow(() -> new IllegalStateException("yt-dlp terminou sem gerar arquivo"));
    }

    /**
     * Só aceita um download se couber um arquivo do tamanho máximo. Assim o disco não
     * enche no meio de um download, o que derrubaria todos os que estão em andamento.
     * O espaço volta sozinho conforme os arquivos expiram (FILE_TTL).
     */
    private void ensureDiskSpace() {
        long usable;
        try {
            usable = storage.usableSpace();
        } catch (IOException e) {
            log.warn("Não foi possível ler o espaço livre do disco", e);
            return;
        }
        if (usable < props.maxFileSize().toBytes()) {
            log.warn("Disco quase cheio ({} bytes livres): download recusado", usable);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "O servidor está ocupado agora. Tente de novo em alguns minutos");
        }
    }

    private void failAndCleanUp(DownloadJob job, String message) {
        job.fail(message);
        storage.delete(job.getId());
    }

    /** Sem limite na fila, qualquer cliente poderia enfileirar downloads sem fim. */
    private static ExecutorService boundedPool(int workers) {
        return new ThreadPoolExecutor(workers, workers, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(workers * MAX_QUEUED_PER_WORKER));
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }
}
