package com.mpconverte.ytdlp;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class YtDlpOutputTest {

    @Test
    void reconheceLinhaDeProgressoEExtraiOPercentual() {
        String line = YtDlpOutput.PROGRESS_PREFIX + " 45.3%";

        assertThat(YtDlpOutput.isProgress(line)).isTrue();
        assertThat(YtDlpOutput.parsePercent(line)).hasValue(45.3);
    }

    @Test
    void progressoSemPercentualFicaVazio() {
        assertThat(YtDlpOutput.parsePercent(YtDlpOutput.PROGRESS_PREFIX + "NA")).isEmpty();
        assertThat(YtDlpOutput.isProgress("[download] Destination: x.mp4")).isFalse();
    }

    @Test
    void lerInfoIgnoraAvisosAntesDosCampos() {
        VideoInfo info = YtDlpOutput.parseInfo(List.of(
                "WARNING: algo", "abc123", "Título", "Canal", "https://img/thumb.jpg", "19.6"));

        assertThat(info).isEqualTo(new VideoInfo("abc123", "Título", "Canal", "https://img/thumb.jpg", 20L));
    }

    @Test
    void camposAusentesViramNulos() {
        VideoInfo info = YtDlpOutput.parseInfo(List.of("abc123", "Título", "NA", "", "NA"));

        assertThat(info.uploader()).isNull();
        assertThat(info.thumbnail()).isNull();
        assertThat(info.durationSeconds()).isNull();
    }
}
