package com.mpconverte.lookup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import com.mpconverte.common.ApiException;
import com.mpconverte.config.AppProperties;
import com.mpconverte.ytdlp.VideoInfo;
import com.mpconverte.ytdlp.VideoQuality;

class VideoLimitsTest {

    private final VideoLimits limits = new VideoLimits(new AppProperties(
            "yt-dlp", Path.of("tmp"), 1, Duration.ofMinutes(1), Duration.ofMinutes(1), List.of("youtu.be"),
            Duration.ofMinutes(90), DataSize.ofMegabytes(100), null));

    private static VideoInfo video(Long seconds, VideoQuality... qualities) {
        return new VideoInfo("abc", "Título", "Canal", null, seconds, List.of(qualities), false);
    }

    @Test
    void tiraDaListaAsQualidadesAcimaDoTamanhoMaximo() {
        VideoQuality small = new VideoQuality(720, 720, 50L * 1024 * 1024);
        VideoQuality unknown = new VideoQuality(480, 480, null);
        VideoQuality huge = new VideoQuality(2160, 2160, 900L * 1024 * 1024);

        assertThat(limits.apply(video(600L, huge, small, unknown)).qualities()).containsExactly(small, unknown);
    }

    @Test
    void recusaVideoLongoDemaisComOLimiteNaMensagem() {
        assertThatThrownBy(() -> limits.apply(video(91L * 60)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("1h30");
    }

    @Test
    void recusaTransmissaoAoVivo() {
        assertThatThrownBy(() -> limits.apply(new VideoInfo("abc", "Título", null, null, null, List.of(), true)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("ao vivo");
    }

    @Test
    void aceitaVideoSemDuracaoQueNaoEAoVivo() {
        assertThat(limits.apply(video(null)).durationSeconds()).isNull();
    }

    @Test
    void recusaQuandoNenhumaQualidadeCabe() {
        assertThatThrownBy(() -> limits.apply(video(600L, new VideoQuality(2160, 2160, 900L * 1024 * 1024))))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void descreveADuracaoComoSeFala() {
        assertThat(VideoLimits.describe(Duration.ofHours(3))).isEqualTo("3 horas");
        assertThat(VideoLimits.describe(Duration.ofMinutes(90))).isEqualTo("1h30");
        assertThat(VideoLimits.describe(Duration.ofMinutes(45))).isEqualTo("45 minutos");
        assertThat(VideoLimits.describe(Duration.ofHours(1))).isEqualTo("1 hora");
    }
}
