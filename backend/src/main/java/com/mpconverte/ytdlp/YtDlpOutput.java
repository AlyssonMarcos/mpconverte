package com.mpconverte.ytdlp;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Interpreta a saída de texto do yt-dlp. */
final class YtDlpOutput {

    static final String PROGRESS_PREFIX = "MPC_PROGRESS ";
    static final String INFO_PREFIX = "MPC_INFO ";
    /** Valor que o yt-dlp imprime para campos ausentes. */
    private static final String NOT_AVAILABLE = "NA";
    /** Percentual como " 45.3%". */
    /** Valores de live_status de transmissão ao vivo, agendada ou recém-encerrada. */
    private static final List<String> LIVE_STATUSES = List.of("is_live", "is_upcoming", "post_live");
    /**
     * Trechos dos erros do yt-dlp quando o site exige login: restrição de idade, "confirme que
     * não é um robô", vídeo privado/de membros. Quase todos terminam sugerindo "--cookies".
     */
    private static final List<String> LOGIN_MARKERS = List.of(
            "Sign in to confirm",
            "inappropriate for some users",
            "age-restricted",
            "members-only",
            "--cookies");
    /** Erros de vídeo privado ou de membros: com cookies válidos de uma conta comum continuam falhando. */
    private static final List<String> PRIVATE_MARKERS = List.of(
            "Private video",
            "This video is private",
            "members-only",
            "Join this channel");
    private static final Pattern PERCENT = Pattern.compile("(\\d+(?:\\.\\d+)?)%");

    /**
     * Etapas de uma busca de informações, na ordem em que o yt-dlp as executa, e o
     * percentual atingido ao chegar em cada uma. Nem toda busca passa por todas.
     */
    private static final List<InfoStage> INFO_STAGES = List.of(
            new InfoStage("Extracting URL", 10),
            new InfoStage("Downloading webpage", 20),
            new InfoStage("player API JSON", 35),
            new InfoStage("Downloading player", 50),
            new InfoStage("[jsc", 65),
            new InfoStage("Downloading m3u8", 80),
            new InfoStage("[info]", 95));

    private record InfoStage(String marker, int percent) {
    }

    private YtDlpOutput() {
    }

    static boolean isProgress(String line) {
        return line.startsWith(PROGRESS_PREFIX);
    }

    static OptionalDouble parsePercent(String line) {
        Matcher matcher = PERCENT.matcher(line);
        return matcher.find() ? OptionalDouble.of(Double.parseDouble(matcher.group(1))) : OptionalDouble.empty();
    }

    /**
     * Mensagem para o usuário quando esta linha indica que um limite barrou o download
     * (o yt-dlp não trata isso como erro: sai com código 0 e sem arquivo).
     */
    static Optional<String> rejectionMessage(String line) {
        if (line.contains("does not pass filter")) {
            return Optional.of("Este vídeo passa do limite de duração ou é uma transmissão ao vivo");
        }
        if (line.contains("unable to obtain file audio codec")) {
            return Optional.of("Este vídeo não tem áudio para extrair");
        }
        if (line.contains("larger than max-filesize")) {
            return Optional.of("O arquivo nesta qualidade passa do limite de tamanho. Escolha uma qualidade menor");
        }
        return Optional.empty();
    }

    /** Se a saída (uma ou mais linhas) indica que o vídeo só abre com login. */
    static boolean needsLogin(String output) {
        return LOGIN_MARKERS.stream().anyMatch(output::contains);
    }

    /**
     * Se o erro é de vídeo privado/de membros (e não de cookies recusados).
     * shortcut: depende do texto em inglês dos erros do yt-dlp; se ele mudar, o aviso de cookies
     * vencidos pode disparar à toa ou sumir. Revisar ao ver falsos avisos de COOKIES_EXPIRADOS.
     */
    static boolean isPrivateOrMembersOnly(String output) {
        return PRIVATE_MARKERS.stream().anyMatch(output::contains);
    }

    static boolean isInfoField(String line) {
        return line.startsWith(INFO_PREFIX);
    }

    /** Percentual da busca correspondente à etapa anunciada nesta linha, se for uma. */
    static OptionalInt infoStagePercent(String line) {
        return INFO_STAGES.stream()
                .filter(stage -> line.contains(stage.marker()))
                .mapToInt(InfoStage::percent)
                .findFirst();
    }

    /** @param fieldLines linhas com {@link #INFO_PREFIX}, na ordem de {@link YtDlpCommands#INFO_FIELDS} */
    static VideoInfo parseInfo(List<String> fieldLines) {
        List<String> fields = fieldLines.stream()
                .map(line -> line.substring(INFO_PREFIX.length()))
                .toList();
        return new VideoInfo(
                valueOrNull(fields.get(0)),
                valueOrNull(fields.get(1)),
                valueOrNull(fields.get(2)),
                valueOrNull(fields.get(3)),
                parseSeconds(fields.get(4)),
                VideoQualities.fromJson(fields.get(5)),
                LIVE_STATUSES.contains(fields.get(6)));
    }

    private static String valueOrNull(String value) {
        return value == null || value.isBlank() || NOT_AVAILABLE.equals(value) ? null : value;
    }

    private static Long parseSeconds(String value) {
        try {
            return valueOrNull(value) == null ? null : Math.round(Double.parseDouble(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
