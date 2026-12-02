package com.mpconverte.download;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.mpconverte.media.MediaFormat;
import com.mpconverte.media.MediaRequest;

class DownloadJobTest {

    private final DownloadJob job = new DownloadJob(new MediaRequest("https://youtu.be/abc", MediaFormat.MP4, null));

    @Test
    void em100PorCentoPassaAProcessarEVoltaABaixarNoSegundoStream() {
        job.reportProgress(100);
        assertThat(job.getStatus()).isEqualTo(JobStatus.PROCESSING);

        job.reportProgress(5);
        assertThat(job.getStatus()).isEqualTo(JobStatus.DOWNLOADING);
        assertThat(job.getProgress()).isEqualTo(5);
    }

    @Test
    void progressoAtrasadoNaoReabreJobTerminado() {
        job.fail("erro");
        job.reportProgress(40);
        job.markDownloading();

        assertThat(job.getStatus()).isEqualTo(JobStatus.ERROR);
        assertThat(job.getProgress()).isZero();
    }

    @Test
    void expiraSoDepoisDeTerminar() {
        Instant future = Instant.now().plusSeconds(60);
        assertThat(job.isFinishedBefore(future)).isFalse();

        job.complete(Path.of("video.mp4"));

        assertThat(job.isFinishedBefore(future)).isTrue();
        assertThat(job.getProgress()).isEqualTo(100);
    }
}
