package com.mpconverte.ytdlp;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mpconverte.ytdlp.VideoQualities.Format;

class VideoQualitiesTest {

    /** Codec realista para o container: H.264 em mp4, VP9 em webm. */
    private static Format video(int width, int height, String ext, Long size) {
        String vcodec = "mp4".equals(ext) ? "avc1.4D401E" : "vp9";
        return new Format(width, height, vcodec, "none", ext, size, null);
    }

    private static Format audio(String ext, Long size) {
        return new Format(null, null, "none", "mp4a", ext, size, null);
    }

    @Test
    void agrupaPorResolucaoDaMaiorParaAMenorESomaOAudioM4a() {
        List<VideoQuality> qualities = VideoQualities.from(List.of(
                video(640, 360, "mp4", 3_000L),
                video(640, 360, "webm", 9_000L),
                video(1920, 1080, "mp4", 20_000L),
                audio("m4a", 500L),
                audio("webm", 800L)));

        assertThat(qualities).containsExactly(
                new VideoQuality(1080, 1080, 20_500L),
                new VideoQuality(360, 360, 3_500L));
    }

    @Test
    void videoVerticalUsaOLadoMenorComoResolucaoEAAlturaNoDownload() {
        assertThat(VideoQualities.from(List.of(video(1080, 1920, "mp4", 10L))))
                .containsExactly(new VideoQuality(1080, 1920, 10L));
    }

    @Test
    void ignoraResolucoesMuitoBaixasESemTamanhoFicaNulo() {
        assertThat(VideoQualities.from(List.of(video(160, 90, "mp4", 1L), video(426, 240, "mp4", null))))
                .containsExactly(new VideoQuality(240, 240, null));
    }

    @Test
    void tamanhoPrefereH264ComoODownload() {
        Format h264 = new Format(1280, 720, "avc1.64001F", "none", "mp4", 5_000L, null);
        Format av1 = new Format(1280, 720, "av01.0.05M.08", "none", "mp4", 9_000L, null);

        assertThat(VideoQualities.from(List.of(av1, h264))).containsExactly(new VideoQuality(720, 720, 5_000L));
    }

    @Test
    void semMp4UsaOTamanhoDeOutroFormato() {
        assertThat(VideoQualities.from(List.of(video(1280, 720, "webm", 7_000L))))
                .containsExactly(new VideoQuality(720, 720, 7_000L));
    }

    @Test
    void lerJsonDoYtDlpIgnorandoCamposAusentes() {
        String json = "[{\"ext\": \"m4a\", \"vcodec\": \"none\", \"acodec\": \"mp4a.40.2\", \"filesize_approx\": 300},"
                + " {\"width\": 1280, \"height\": 720, \"vcodec\": \"avc1\", \"acodec\": \"none\", \"ext\": \"mp4\","
                + " \"filesize\": 4000}]";

        assertThat(VideoQualities.fromJson(json)).containsExactly(new VideoQuality(720, 720, 4_300L));
        assertThat(VideoQualities.fromJson("NA")).isEmpty();
    }

    /** Saída real de um vídeo público do Facebook: formatos sd/hd sem altura, codec nem tamanho. */
    @Test
    void facebookSemAlturaFicaSemListaEODownloadUsaOMelhor() {
        assertThat(VideoQualities.fromJson("[{\"ext\": \"mp4\"}, {\"ext\": \"mp4\"}]")).isEmpty();
    }

    /** Saída real de um Reel público do Instagram (resumida): progressivos sem altura e DASH só vídeo. */
    @Test
    void instagramUsaOsFormatosDashComAlturaESemTamanho() {
        String json = "[{\"acodec\": \"none\", \"ext\": \"mp4\"},"
                + " {\"width\": 472, \"height\": 840, \"vcodec\": \"avc1.64001F\", \"acodec\": \"none\", \"ext\": \"mp4\"},"
                + " {\"width\": 720, \"height\": 1280, \"vcodec\": \"avc1.64001F\", \"acodec\": \"none\", \"ext\": \"mp4\"},"
                + " {\"width\": 720, \"height\": 1280, \"vcodec\": \"avc1.64001F\", \"acodec\": \"none\", \"ext\": \"mp4\"}]";

        assertThat(VideoQualities.fromJson(json)).containsExactly(
                new VideoQuality(720, 1280, null),
                new VideoQuality(472, 840, null));
    }

    @Test
    void formatoComAudioJuntoECodecDesconhecidoEntraNaLista() {
        String json = "[{\"width\": 640, \"height\": 360, \"acodec\": \"mp4a.40.2\", \"ext\": \"mp4\","
                + " \"filesize_approx\": 2000}]";

        assertThat(VideoQualities.fromJson(json)).containsExactly(new VideoQuality(360, 360, 2_000L));
    }
}
