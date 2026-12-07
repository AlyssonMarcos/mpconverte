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

    /** Campos impressos pela busca, um por linha, nesta ordem (lidos por {@link YtDlpOutput#parseInfo}). */
    static final List<String> INFO_FIELDS = List.of(
            "%(id)s",
            "%(title)s",
            "%(uploader)s",
            "%(thumbnail)s",
            "%(duration)s",
            // Lista de formatos em JSON, só com o necessário para montar as qualidades.
            "%(formats.:.{width,height,vcodec,acodec,ext,filesize,filesize_approx})j",
            "%(live_status)s");
    private static final Duration INFO_TIMEOUT = Duration.ofSeconds(60);
    private static final Duration UPDATE_TIMEOUT = Duration.ofMinutes(2);
    /** --no-playlist só vale para vídeo dentro de playlist; link de playlist/canal puro baixaria tudo. */
    private static final List<String> SINGLE_VIDEO = List.of("--no-playlist", "--playlist-items", "1");
    private static final List<String> MP3_OPTIONS =
            List.of("-f", "ba/b", "-x", "--audio-format", "mp3", "--audio-quality", "0");

    private final AppProperties props;

    public YtDlpCommands(AppProperties props) {
        this.props = props;
    }

    /** @param cookies cópia temporária dos cookies, ou nulo para buscar sem login */
    public ProcessCommand info(String url, Path cookies) {
        List<String> args = new ArrayList<>();
        args.add(props.ytdlpBinary());
        args.addAll(SINGLE_VIDEO);
        // --print liga o modo silencioso; --no-quiet traz de volta as linhas de etapa
        // ("Downloading webpage"...), usadas para calcular o progresso da busca.
        args.addAll(List.of("--skip-download", "--no-warnings", "--no-quiet"));
        INFO_FIELDS.forEach(field -> args.addAll(List.of("--print", YtDlpOutput.INFO_PREFIX + field)));
        args.addAll(cookieOptions(cookies));
        args.addAll(List.of("--", url));
        return new ProcessCommand(args, null, INFO_TIMEOUT);
    }

    /** Atualiza o próprio yt-dlp para a versão mais nova. */
    public ProcessCommand update() {
        return new ProcessCommand(List.of(props.ytdlpBinary(), "-U"), null, UPDATE_TIMEOUT);
    }

    /** @param cookies cópia temporária dos cookies, ou nulo para baixar sem login */
    public ProcessCommand download(MediaRequest request, Path outputDir, Path cookies) {
        List<String> args = new ArrayList<>();
        args.add(props.ytdlpBinary());
        args.addAll(SINGLE_VIDEO);
        args.addAll(List.of(
                "--newline",
                "--progress-template", "download:" + YtDlpOutput.PROGRESS_PREFIX + "%(progress._percent_str)s",
                "--windows-filenames", "--trim-filenames", "150",
                "-o", "%(title)s.%(ext)s"));
        args.addAll(limitOptions());
        args.addAll(formatOptions(request));
        args.addAll(cookieOptions(cookies));
        args.addAll(List.of("--", request.url()));
        return new ProcessCommand(args, outputDir, props.downloadTimeout());
    }

    /**
     * Repete no download os limites que a busca já aplica, para valerem mesmo se alguém
     * chamar a API direto. Quando um limite barra o vídeo, o yt-dlp sai com código 0 sem
     * gerar arquivo; {@link YtDlpOutput#rejectionMessage} reconhece a mensagem. O "?" deixa
     * passar vídeo sem duração informada (Instagram); o limite de tamanho continua valendo.
     */
    private List<String> limitOptions() {
        return List.of(
                "--match-filters", "!is_live & duration <=? " + props.maxVideoDuration().toSeconds(),
                "--max-filesize", String.valueOf(props.maxFileSize().toBytes()));
    }

    private static List<String> cookieOptions(Path cookies) {
        return cookies == null ? List.of() : List.of("--cookies", cookies.toString());
    }

    private static List<String> formatOptions(MediaRequest request) {
        if (request.format() == MediaFormat.MP3) {
            return MP3_OPTIONS;
        }
        return List.of("-f", videoFormatSelector(request.maxHeight()), "--merge-output-format", "mp4");
    }

    /**
     * Primeiro a altura exata escolhida na lista, preferindo H.264 + áudio m4a (toca em
     * qualquer aparelho e junta sem recodificar). O YouTube só tem H.264 até 1080p; acima
     * disso usa outro vídeo mp4 (AV1) e depois qualquer codec. Se a altura exata sumir,
     * cai para a melhor opção abaixo dela e, por último, o melhor arquivo.
     */
    static String videoFormatSelector(Integer maxHeight) {
        if (maxHeight == null) {
            return String.join("/", "bv*[ext=mp4]+ba[ext=m4a]", "b[ext=mp4]", "bv*+ba", "b");
        }
        String exact = "[height=" + maxHeight + "]";
        String atMost = "[height<=" + maxHeight + "]";
        return String.join("/",
                "bv*" + exact + "[vcodec^=avc1]+ba[ext=m4a]",
                "bv*" + exact + "[ext=mp4]+ba[ext=m4a]",
                "bv*" + exact + "+ba",
                "bv*" + atMost + "[ext=mp4]+ba[ext=m4a]",
                "b" + atMost + "[ext=mp4]",
                "bv*" + atMost + "+ba",
                "b" + atMost,
                "b");
    }
}
