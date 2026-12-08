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
    void lerInfoUsaSoAsLinhasComPrefixo() {
        String p = YtDlpOutput.INFO_PREFIX;
        VideoInfo info = YtDlpOutput.parseInfo(List.of(
                p + "abc123", p + "Título", p + "Canal", p + "https://img/thumb.jpg", p + "19.6",
                p + "[{\"width\": 320, \"height\": 240, \"vcodec\": \"avc1\", \"acodec\": \"none\","
                        + " \"ext\": \"mp4\", \"filesize\": 1000}]",
                p + "not_live"));

        assertThat(info).isEqualTo(new VideoInfo("abc123", "Título", "Canal", "https://img/thumb.jpg", 20L,
                List.of(new VideoQuality(240, 240, 1000L)), false));
    }

    @Test
    void camposAusentesViramNulos() {
        String p = YtDlpOutput.INFO_PREFIX;
        VideoInfo info = YtDlpOutput.parseInfo(List.of(p + "abc123", p + "Título", p + "NA", p, p + "NA", p + "NA", p + "NA"));

        assertThat(info.uploader()).isNull();
        assertThat(info.thumbnail()).isNull();
        assertThat(info.durationSeconds()).isNull();
        assertThat(info.qualities()).isEmpty();
        assertThat(info.live()).isFalse();
    }

    @Test
    void transmissaoAoVivoOuAgendadaEMarcadaComoAoVivo() {
        String p = YtDlpOutput.INFO_PREFIX;
        for (String status : List.of("is_live", "is_upcoming", "post_live")) {
            assertThat(YtDlpOutput.parseInfo(List.of(p + "a", p + "T", p, p, p + "NA", p + "NA", p + status)).live())
                    .isTrue();
        }
        assertThat(YtDlpOutput.parseInfo(List.of(p + "a", p + "T", p, p, p + "60", p + "NA", p + "was_live")).live())
                .isFalse();
    }

    @Test
    void etapasDaBuscaAvancamOPercentual() {
        assertThat(YtDlpOutput.infoStagePercent("[youtube] Extracting URL: https://youtu.be/x")).hasValue(10);
        assertThat(YtDlpOutput.infoStagePercent("[youtube] x: Downloading webpage")).hasValue(20);
        assertThat(YtDlpOutput.infoStagePercent("[youtube] x: Downloading tv player API JSON")).hasValue(35);
        assertThat(YtDlpOutput.infoStagePercent("[youtube] x: Downloading player 21c1f4b5-tv")).hasValue(50);
        assertThat(YtDlpOutput.infoStagePercent("[youtube] [jsc:deno] Solving JS challenges using deno")).hasValue(65);
        assertThat(YtDlpOutput.infoStagePercent("[youtube] x: Downloading m3u8 information")).hasValue(80);
        assertThat(YtDlpOutput.infoStagePercent("[info] x: Downloading 1 format(s): 395+251")).hasValue(95);
        assertThat(YtDlpOutput.infoStagePercent("WARNING: qualquer coisa")).isEmpty();
    }

    @Test
    void separaCamposDasDemaisLinhas() {
        assertThat(YtDlpOutput.isInfoField(YtDlpOutput.INFO_PREFIX + "abc")).isTrue();
        assertThat(YtDlpOutput.isInfoField("[youtube] Extracting URL")).isFalse();
    }

    @Test
    void reconheceDownloadBarradoPorLimite() {
        assertThat(YtDlpOutput.rejectionMessage(
                "[download] Vídeo does not pass filter (!is_live & duration <= 10800), skipping ..")).isPresent();
        assertThat(YtDlpOutput.rejectionMessage(
                "[download] File is larger than max-filesize (309288 bytes > 100000 bytes). Aborting.")).isPresent();
        assertThat(YtDlpOutput.rejectionMessage(
                "ERROR: Postprocessing: WARNING: unable to obtain file audio codec with ffprobe")).isPresent();
        assertThat(YtDlpOutput.rejectionMessage("[download] Destination: x.mp4")).isEmpty();
    }

    @Test
    void reconheceErrosQueExigemLogin() {
        assertThat(YtDlpOutput.needsLogin("ERROR: [youtube] abc: Sign in to confirm your age. This video may be inappropriate for some users.")).isTrue();
        assertThat(YtDlpOutput.needsLogin("ERROR: [youtube] abc: Sign in to confirm you're not a bot. Use --cookies-from-browser or --cookies")).isTrue();
        assertThat(YtDlpOutput.needsLogin("ERROR: [youtube] abc: Video unavailable")).isFalse();
    }

    @Test
    void reconheceVideoPrivadoOuDeMembros() {
        assertThat(YtDlpOutput.isPrivateOrMembersOnly("ERROR: [youtube] abc: Private video. Sign in if you've been granted access")).isTrue();
        assertThat(YtDlpOutput.isPrivateOrMembersOnly("ERROR: [youtube] abc: Join this channel to get access to members-only content")).isTrue();
        assertThat(YtDlpOutput.isPrivateOrMembersOnly("ERROR: [youtube] abc: Sign in to confirm you're not a bot. Use --cookies")).isFalse();
    }
}
