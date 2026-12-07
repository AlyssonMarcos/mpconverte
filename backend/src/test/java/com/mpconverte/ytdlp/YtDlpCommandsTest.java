package com.mpconverte.ytdlp;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import com.mpconverte.config.AppProperties;
import com.mpconverte.media.MediaFormat;
import com.mpconverte.media.MediaRequest;
import com.mpconverte.process.ProcessCommand;

class YtDlpCommandsTest {

    private static final String URL = "https://youtu.be/abc";
    private static final Duration DOWNLOAD_TIMEOUT = Duration.ofMinutes(7);

    private final YtDlpCommands commands = new YtDlpCommands(new AppProperties(
            "yt-dlp", Path.of("tmp"), 1, DOWNLOAD_TIMEOUT, Duration.ofMinutes(1), List.of("youtu.be"), Duration.ofHours(3), DataSize.ofGigabytes(4), null));

    @Test
    void urlSempreVemDepoisDoSeparadorDeOpcoes() {
        for (ProcessCommand command : List.of(
                commands.info(URL, null),
                commands.download(new MediaRequest(URL, MediaFormat.MP4, null), Path.of("out"), null))) {
            List<String> args = command.args();
            assertThat(args.subList(args.size() - 2, args.size())).containsExactly("--", URL);
        }
    }

    @Test
    void baixaApenasUmVideoMesmoComLinkDePlaylist() {
        assertThat(commands.info(URL, null).args()).containsSequence("--playlist-items", "1");
        assertThat(commands.download(new MediaRequest(URL, MediaFormat.MP3, null), Path.of("out"), null).args())
                .containsSequence("--playlist-items", "1");
    }

    @Test
    void buscaMostraAsEtapasEMarcaOsCampos() {
        List<String> args = commands.info(URL, null).args();

        assertThat(args).contains("--no-quiet");
        assertThat(args).containsSequence("--print", YtDlpOutput.INFO_PREFIX + "%(title)s");
        assertThat(args).anyMatch(arg -> arg.startsWith(YtDlpOutput.INFO_PREFIX + "%(formats.:."));
    }

    @Test
    void mp3ExtraiOAudio() {
        ProcessCommand command = commands.download(new MediaRequest(URL, MediaFormat.MP3, null), Path.of("out"), null);

        assertThat(command.args()).containsSequence("-x", "--audio-format", "mp3");
        assertThat(command.workDir()).isEqualTo(Path.of("out"));
        assertThat(command.timeout()).isEqualTo(DOWNLOAD_TIMEOUT);
    }

    @Test
    void mp4PedeAAlturaExataAntesDeAceitarMenor() {
        ProcessCommand command = commands.download(new MediaRequest(URL, MediaFormat.MP4, 1440), Path.of("out"), null);
        String selector = YtDlpCommands.videoFormatSelector(1440);

        assertThat(command.args()).containsSequence("-f", selector);
        assertThat(command.args()).containsSequence("--merge-output-format", "mp4");
        String[] alternatives = selector.split("/");
        assertThat(alternatives[0]).isEqualTo("bv*[height=1440][vcodec^=avc1]+ba[ext=m4a]");
        assertThat(alternatives[2]).isEqualTo("bv*[height=1440]+ba");
        // Nenhuma alternativa "até 1440" pode vir antes das de altura exata (senão 1440 vira 1080 em H.264).
        assertThat(selector.indexOf("[height<=1440]")).isGreaterThan(selector.lastIndexOf("[height=1440]"));
        assertThat(alternatives[alternatives.length - 1]).isEqualTo("b");
    }

    @Test
    void mp4SemQualidadeUsaOMelhorDisponivel() {
        assertThat(YtDlpCommands.videoFormatSelector(null)).doesNotContain("height");
    }

    @Test
    void downloadAplicaOsLimitesDeDuracaoETamanho() {
        List<String> args = commands.download(new MediaRequest(URL, MediaFormat.MP4, 720), Path.of("out"), null).args();

        assertThat(args).containsSequence("--match-filters", "!is_live & duration <=? 10800");
        assertThat(args).containsSequence("--max-filesize", String.valueOf(4L * 1024 * 1024 * 1024));
    }

    @Test
    void cookiesSoEntramQuandoInformados() {
        MediaRequest request = new MediaRequest(URL, MediaFormat.MP4, null);
        assertThat(commands.info(URL, null).args()).doesNotContain("--cookies");
        assertThat(commands.download(request, Path.of("out"), null).args()).doesNotContain("--cookies");
        assertThat(commands.info(URL, Path.of("c.txt")).args()).containsSequence("--cookies", Path.of("c.txt").toString());
        assertThat(commands.download(request, Path.of("out"), Path.of("c.txt")).args())
                .containsSequence("--cookies", Path.of("c.txt").toString());
    }
}
