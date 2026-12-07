package com.mpconverte.download;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.function.DoubleConsumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.util.unit.DataSize;

import com.mpconverte.common.ApiException;
import com.mpconverte.config.AppProperties;
import com.mpconverte.media.MediaFormat;
import com.mpconverte.media.MediaRequest;
import com.mpconverte.ytdlp.YtDlpService;

/** Fila, limpeza de arquivos e recusas do DownloadService, com um yt-dlp falso. */
class DownloadServiceTest {

    private static final MediaRequest REQUEST = new MediaRequest("https://youtu.be/jNQXAC9IVRw", MediaFormat.MP4, null);
    private static final Duration WAIT = Duration.ofSeconds(5);

    @TempDir
    Path root;

    private DownloadService service;

    @AfterEach
    void shutdown() {
        if (service != null) {
            service.shutdown();
        }
    }

    /** yt-dlp falso: grava um arquivo na pasta do job e termina com o resultado dado. */
    private static YtDlpService fakeYtDlp(boolean success) {
        return new YtDlpService(null, null, null) {
            @Override
            public DownloadResult download(MediaRequest request, Path outputDir, DoubleConsumer onProgress) {
                try {
                    Files.write(outputDir.resolve(success ? "video.mp4" : "video.mp4.part"), new byte[10]);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
                onProgress.accept(100);
                return new DownloadResult(success, "saida do yt-dlp");
            }
        };
    }

    private DownloadService serviceWith(YtDlpService ytDlp, Duration fileTtl, DataSize maxFileSize) throws IOException {
        AppProperties props = new AppProperties("yt-dlp", root, 1, Duration.ofMinutes(1), fileTtl,
                List.of("youtu.be"), Duration.ofHours(3), maxFileSize, null);
        service = new DownloadService(props, ytDlp, new DownloadStorage(props));
        return service;
    }

    private static DownloadJob awaitFinished(DownloadJob job) throws InterruptedException {
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (!job.isFinished() && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
        assertThat(job.isFinished()).as("job terminou").isTrue();
        return job;
    }

    @Test
    void entregaOArquivoEnquantoNaoExpira() throws Exception {
        DownloadService downloads = serviceWith(fakeYtDlp(true), Duration.ofHours(1), DataSize.ofMegabytes(1));

        DownloadJob job = awaitFinished(downloads.start(REQUEST));
        downloads.removeExpiredJobs();

        assertThat(job.getStatus()).isEqualTo(JobStatus.DONE);
        assertThat(downloads.getReadyFile(job.getId())).isEqualTo(root.resolve(job.getId()).resolve("video.mp4"));
    }

    @Test
    void apagaJobEArquivoDepoisDoPrazo() throws Exception {
        DownloadService downloads = serviceWith(fakeYtDlp(true), Duration.ZERO, DataSize.ofMegabytes(1));

        DownloadJob job = awaitFinished(downloads.start(REQUEST));
        Thread.sleep(5); // passa do prazo zero
        downloads.removeExpiredJobs();

        assertThat(root.resolve(job.getId())).doesNotExist();
        assertThatThrownBy(() -> downloads.get(job.getId()))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void downloadQueFalhaApagaAPastaDoJob() throws Exception {
        DownloadService downloads = serviceWith(fakeYtDlp(false), Duration.ofHours(1), DataSize.ofMegabytes(1));

        DownloadJob job = awaitFinished(downloads.start(REQUEST));

        assertThat(job.getStatus()).isEqualTo(JobStatus.ERROR);
        assertThat(job.getError()).isNotBlank();
        assertThat(root.resolve(job.getId())).doesNotExist();
    }

    @Test
    void recusaQuandoNaoCabeUmArquivoDoTamanhoMaximo() throws Exception {
        // Nenhum disco de teste tem 1 exabyte livre.
        DownloadService downloads = serviceWith(fakeYtDlp(true), Duration.ofHours(1), DataSize.ofTerabytes(1_000_000));

        assertThatThrownBy(() -> downloads.start(REQUEST))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void recusaQuandoAFilaEstaCheia() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        YtDlpService blocked = new YtDlpService(null, null, null) {
            @Override
            public DownloadResult download(MediaRequest request, Path outputDir, DoubleConsumer onProgress) {
                try {
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return new DownloadResult(false, "");
            }
        };
        DownloadService downloads = serviceWith(blocked, Duration.ofHours(1), DataSize.ofMegabytes(1));

        // 1 worker ocupado + 10 na fila; o próximo é recusado.
        for (int i = 0; i < 11; i++) {
            downloads.start(REQUEST);
        }
        try {
            assertThatThrownBy(() -> downloads.start(REQUEST))
                    .isInstanceOfSatisfying(ApiException.class,
                            e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        } finally {
            release.countDown();
        }
    }
}
