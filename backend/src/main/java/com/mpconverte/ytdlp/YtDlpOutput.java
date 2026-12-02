package com.mpconverte.ytdlp;

import java.util.List;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Interpreta a saída de texto do yt-dlp. */
final class YtDlpOutput {

    static final String PROGRESS_PREFIX = "MPC_PROGRESS ";
    /** Valor que o yt-dlp imprime para campos ausentes. */
    private static final String NOT_AVAILABLE = "NA";
    /** Percentual como " 45.3%". */
    private static final Pattern PERCENT = Pattern.compile("(\\d+(?:\\.\\d+)?)%");

    private YtDlpOutput() {
    }

    static boolean isProgress(String line) {
        return line.startsWith(PROGRESS_PREFIX);
    }

    static OptionalDouble parsePercent(String line) {
        Matcher matcher = PERCENT.matcher(line);
        return matcher.find() ? OptionalDouble.of(Double.parseDouble(matcher.group(1))) : OptionalDouble.empty();
    }

    /** Usa as últimas linhas (avisos podem aparecer antes), na ordem de {@link YtDlpCommands#INFO_FIELDS}. */
    static VideoInfo parseInfo(List<String> lines) {
        List<String> fields = lines.subList(lines.size() - YtDlpCommands.INFO_FIELDS.size(), lines.size());
        return new VideoInfo(
                valueOrNull(fields.get(0)),
                valueOrNull(fields.get(1)),
                valueOrNull(fields.get(2)),
                valueOrNull(fields.get(3)),
                parseSeconds(fields.get(4)));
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
