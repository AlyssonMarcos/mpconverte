package com.mpconverte.ytdlp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.DoubleConsumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.mpconverte.common.ApiException;
import com.mpconverte.config.AppProperties;
import com.mpconverte.media.MediaRequest;
import com.mpconverte.process.ProcessRunner;

/** Operações de alto nível sobre o yt-dlp: consultar um vídeo e baixá-lo. */
@Service
public class YtDlpService {

    private static final Logger log = LoggerFactory.getLogger(YtDlpService.class);
    private static final int DIAGNOSTIC_LINES = 20;
    private static final long COOKIES_WARNING_INTERVAL_MS = 60 * 60 * 1000L;
    static final String LOGIN_REQUIRED_MESSAGE =
            "Este vídeo é privado ou exclusivo para membros e não pode ser baixado.";

    private final YtDlpCommands commands;
    private final ProcessRunner runner;
    private final AppProperties props;
    /** Quando saiu o último aviso de cookies vencidos (no máximo 1 por hora). */
    private final AtomicLong lastCookiesWarning = new AtomicLong();

    public YtDlpService(YtDlpCommands commands, ProcessRunner runner, AppProperties props) {
        this.commands = commands;
        this.runner = runner;
        this.props = props;
    }

    /** Consulta o vídeo, informando o percentual da busca por etapa. Bloqueia até terminar. */
    public VideoInfo fetchInfo(String url, IntConsumer onProgress) {
        InfoRun run = retryWithCookies(cookies -> runInfo(url, cookies, onProgress),
                r -> r.ok() ? "" : r.output());
        if (!run.ok()) {
            log.warn("yt-dlp falhou ao obter info (exit={}):\n{}", run.exitCode(), run.output());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Não encontramos esse vídeo. Confira se o link está certo e se o vídeo é público");
        }
        return YtDlpOutput.parseInfo(run.fieldLines());
    }

    private InfoRun runInfo(String url, Path cookies, IntConsumer onProgress) {
        Deque<String> fieldLines = new ConcurrentLinkedDeque<>();
        Deque<String> lastLines = new ConcurrentLinkedDeque<>();
        int exitCode = runner.run(commands.info(url, cookies), line -> {
            if (YtDlpOutput.isInfoField(line)) {
                fieldLines.addLast(line);
            } else {
                YtDlpOutput.infoStagePercent(line).ifPresent(onProgress);
                keepLast(lastLines, line);
            }
        });
        return new InfoRun(exitCode, List.copyOf(fieldLines), String.join("\n", lastLines));
    }

    private record InfoRun(int exitCode, List<String> fieldLines, String output) {
        boolean ok() {
            return exitCode == 0 && fieldLines.size() == YtDlpCommands.INFO_FIELDS.size();
        }
    }

    /** Baixa para {@code outputDir}, informando o percentual. Bloqueia até terminar. */
    public DownloadResult download(MediaRequest request, Path outputDir, DoubleConsumer onProgress) {
        return retryWithCookies(cookies -> runDownload(request, outputDir, cookies, onProgress),
                r -> r.success() ? "" : r.output());
    }

    private DownloadResult runDownload(MediaRequest request, Path outputDir, Path cookies, DoubleConsumer onProgress) {
        // Concorrente: a thread leitora ainda pode escrever quando o resultado é montado.
        Deque<String> lastLines = new ConcurrentLinkedDeque<>();
        AtomicReference<String> rejection = new AtomicReference<>();
        int exitCode = runner.run(commands.download(request, outputDir, cookies), line -> {
            if (YtDlpOutput.isProgress(line)) {
                YtDlpOutput.parsePercent(line).ifPresent(onProgress);
                return;
            }
            YtDlpOutput.rejectionMessage(line).ifPresent(rejection::set);
            keepLast(lastLines, line);
        });
        if (rejection.get() != null) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, rejection.get());
        }
        return new DownloadResult(exitCode == 0, String.join("\n", lastLines));
    }

    /**
     * Roda sem cookies; se o site pedir login e houver cookies configurados, repete uma vez
     * com uma cópia temporária deles (o yt-dlp regrava o arquivo ao terminar, e o original
     * fica montado como somente leitura e pode ser usado por execuções em paralelo).
     *
     * @param errorOutput saída do yt-dlp se a tentativa falhou, ou vazio se deu certo
     */
    <T> T retryWithCookies(Function<Path, T> attempt, Function<T, String> errorOutput) {
        T result = attempt.apply(null);
        if (!YtDlpOutput.needsLogin(errorOutput.apply(result))) {
            return result;
        }
        Path copy = copyCookies(props.cookiesFile());
        if (copy == null) {
            return result;
        }
        try {
            T retry = attempt.apply(copy);
            String retryError = errorOutput.apply(retry);
            if (YtDlpOutput.needsLogin(retryError)) {
                if (!YtDlpOutput.isPrivateOrMembersOnly(retryError)) {
                    warnCookiesExpired(System.currentTimeMillis());
                }
                throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, LOGIN_REQUIRED_MESSAGE);
            }
            return retry;
        } finally {
            try {
                Files.deleteIfExists(copy);
            } catch (IOException e) {
                log.warn("Não foi possível apagar a cópia temporária dos cookies ({})", e.getClass().getSimpleName());
            }
        }
    }

    /** Registra o aviso de cookies vencidos, no máximo 1 vez por hora; devolve se registrou. */
    boolean warnCookiesExpired(long nowMs) {
        long last = lastCookiesWarning.get();
        if (nowMs - last < COOKIES_WARNING_INTERVAL_MS || !lastCookiesWarning.compareAndSet(last, nowMs)) {
            return false;
        }
        log.warn("COOKIES_EXPIRADOS: a tentativa com cookies também pediu login; renove secrets/cookies.txt");
        return true;
    }

    /** Cópia temporária (só o dono lê) do arquivo de cookies, ou nulo se não configurado ou ilegível. */
    static Path copyCookies(String cookiesFile) {
        if (cookiesFile == null || cookiesFile.isBlank()) {
            return null;
        }
        Path copy = null;
        try {
            copy = Files.createTempFile("mpc-cookies-", ".txt");
            return Files.copy(Path.of(cookiesFile), copy, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            // Sem o caminho nem o conteúdo no log; seguir sem cookies é melhor que derrubar o serviço.
            log.warn("Arquivo de COOKIES_FILE ausente ou ilegível ({}); seguindo sem cookies", e.getClass().getSimpleName());
            if (copy != null) {
                try {
                    Files.deleteIfExists(copy);
                } catch (IOException ignored) {
                    // Some com a limpeza do sistema.
                }
            }
            return null;
        }
    }

    private static void keepLast(Deque<String> lines, String line) {
        if (lines.size() >= DIAGNOSTIC_LINES) {
            lines.pollFirst();
        }
        lines.addLast(line);
    }

    /** @param output últimas linhas do yt-dlp, para diagnóstico quando falha */
    public record DownloadResult(boolean success, String output) {
    }
}
