package com.mpconverte.ytdlp;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mpconverte.config.AppProperties;
import com.mpconverte.media.MediaFormat;
import com.mpconverte.media.MediaRequest;
import com.mpconverte.process.ProcessCommand;

class YtDlpCommandsTest {

    private static final String URL = "https://youtu.be/abc";
    private static final Duration DOWNLOAD_TIMEOUT = Duration.ofMinutes(7);

    private final YtDlpCommands commands = new YtDlpCommands(new AppProperties(
            "yt-dlp", Path.of("tmp"), 1, DOWNLOAD_TIMEOUT, Duration.ofMinutes(1), List.of("youtu.be")));

    @Test
    void urlSempreVemDepoisDoSeparadorDeOpcoes() {
        for (ProcessCommand command : List.of(
                commands.info(URL),
                commands.download(new MediaRequest(URL, MediaFormat.MP4, null), Path.of("out")))) {
            List<String> args = command.args();
            assertThat(args.subList(args.size() - 2, args.size())).containsExactly("--", URL);
        }
    }

    @Test
    void baixaApenasUmVideoMesmoComLinkDePlaylist() {
        assertThat(commands.info(URL).args()).containsSequence("--playlist-items", "1");
        assertThat(commands.download(new MediaRequest(URL, MediaFormat.MP3, null), Path.of("out")).args())
                .containsSequence("--playlist-items", "1");
    }

    @Test
    void buscaMostraAsEtapasEMarcaOsCampos() {
        List<String> args = commands.info(URL).args();

        assertThat(args).contains("--no-quiet");
        assertThat(args).containsSequence("--print", YtDlpOutput.INFO_PREFIX + "%(title)s");
    }

    @Test
    void mp3ExtraiOAudio() {
        ProcessCommand command = commands.download(new MediaRequest(URL, MediaFormat.MP3, null), Path.of("out"));

        assertThat(command.args()).containsSequence("-x", "--audio-format", "mp3");
        assertThat(command.workDir()).isEqualTo(Path.of("out"));
        assertThat(command.timeout()).isEqualTo(DOWNLOAD_TIMEOUT);
    }

    @Test
    void mp4LimitaAAlturaEmTodasAsAlternativas() {
        ProcessCommand command = commands.download(new MediaRequest(URL, MediaFormat.MP4, 720), Path.of("out"));

        assertThat(command.args()).containsSequence("-f", YtDlpCommands.videoFormatSelector(720));
        assertThat(command.args()).containsSequence("--merge-output-format", "mp4");
        assertThat(YtDlpCommands.videoFormatSelector(720))
                .isEqualTo("bv*[height<=720][ext=mp4]+ba[ext=m4a]/b[height<=720][ext=mp4]"
                        + "/bv*[height<=720]+ba/b[height<=720]/b");
    }

    @Test
    void mp4SemQualidadeUsaOMelhorDisponivel() {
        assertThat(YtDlpCommands.videoFormatSelector(null)).doesNotContain("height");
    }
}
