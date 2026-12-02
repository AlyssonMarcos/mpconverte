package com.mpconverte.ytdlp;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.mpconverte.config.AppProperties;
import com.mpconverte.media.MediaFormat;
import com.mpconverte.media.MediaRequest;
import com.mpconverte.process.ProcessCommand;

/**
 * Monta as linhas de comando do yt-dlp. A URL sempre vem depois de "--",
 * então não pode ser interpretada como opção.
 */
@Component
public class YtDlpCommands {

    static final List<String> INFO_FIELDS = List.of("id", "title", "uploader", "thumbnail", "duration");
    private static final Duration INFO_TIMEOUT = Duration.ofSeconds(60);
    /** --no-playlist só vale para vídeo dentro de playlist; link de playlist/canal puro baixaria tudo. */
    private static final List<String> SINGLE_VIDEO = List.of("--no-playlist", "--playlist-items", "1");
    private static final List<String> MP3_OPTIONS =
            List.of("-f", "ba/b", "-x", "--audio-format", "mp3", "--audio-quality", "0");

    private final AppProperties props;

    public YtDlpCommands(AppProperties props) {
        this.props = props;
    }

    public ProcessCommand info(String url) {
        List<String> args = new ArrayList<>();
        args.add(props.ytdlpBinary());
        args.addAll(SINGLE_VIDEO);
        // --print liga o modo silencioso; --no-quiet traz de volta as linhas de etapa
        // ("Downloading webpage"...), usadas para calcular o progresso da busca.
        args.addAll(List.of("--skip-download", "--no-warnings", "--no-quiet"));
        INFO_FIELDS.forEach(field ->
                args.addAll(List.of("--print", YtDlpOutput.INFO_PREFIX + "%(" + field + ")s")));
        args.addAll(List.of("--", url));
        return new ProcessCommand(args, null, INFO_TIMEOUT);
    }

    public ProcessCommand download(MediaRequest request, Path outputDir) {
        List<String> args = new ArrayList<>();
        args.add(props.ytdlpBinary());
        args.addAll(SINGLE_VIDEO);
        args.addAll(List.of(
                "--newline",
                "--progress-template", "download:" + YtDlpOutput.PROGRESS_PREFIX + "%(progress._percent_str)s",
                "--windows-filenames", "--trim-filenames", "150",
                "-o", "%(title)s.%(ext)s"));
        args.addAll(formatOptions(request));
        args.addAll(List.of("--", request.url()));
        return new ProcessCommand(args, outputDir, props.downloadTimeout());
    }

    private static List<String> formatOptions(MediaRequest request) {
        if (request.format() == MediaFormat.MP3) {
            return MP3_OPTIONS;
        }
        return List.of("-f", videoFormatSelector(request.maxHeight()), "--merge-output-format", "mp4");
    }

    /**
     * Prefere vídeo mp4 + áudio m4a (junção sem recodificar). Se não houver, aceita
     * qualquer combinação dentro da altura e, por último, o melhor arquivo único.
     */
    static String videoFormatSelector(Integer maxHeight) {
        String h = maxHeight == null ? "" : "[height<=" + maxHeight + "]";
        return String.join("/",
                "bv*" + h + "[ext=mp4]+ba[ext=m4a]",
                "b" + h + "[ext=mp4]",
                "bv*" + h + "+ba",
                "b" + h,
                "b");
    }
}
