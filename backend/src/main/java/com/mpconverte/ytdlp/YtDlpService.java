package com.mpconverte.ytdlp;

import java.nio.file.Path;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.mpconverte.common.ApiException;
import com.mpconverte.media.MediaRequest;
import com.mpconverte.process.ProcessRunner;

/** Operações de alto nível sobre o yt-dlp: consultar um vídeo e baixá-lo. */
@Service
public class YtDlpService {

    private static final Logger log = LoggerFactory.getLogger(YtDlpService.class);
    private static final int DIAGNOSTIC_LINES = 20;

    private final YtDlpCommands commands;
    private final ProcessRunner runner;

    public YtDlpService(YtDlpCommands commands, ProcessRunner runner) {
        this.commands = commands;
        this.runner = runner;
    }

    /** Consulta o vídeo, informando o percentual da busca por etapa. Bloqueia até terminar. */
    public VideoInfo fetchInfo(String url, IntConsumer onProgress) {
        Deque<String> fieldLines = new ConcurrentLinkedDeque<>();
        Deque<String> lastLines = new ConcurrentLinkedDeque<>();
        int exitCode = runner.run(commands.info(url), line -> {
            if (YtDlpOutput.isInfoField(line)) {
                fieldLines.addLast(line);
            } else {
                YtDlpOutput.infoStagePercent(line).ifPresent(onProgress);
                keepLast(lastLines, line);
            }
        });
        if (exitCode != 0 || fieldLines.size() != YtDlpCommands.INFO_FIELDS.size()) {
            log.warn("yt-dlp falhou ao obter info (exit={}):\n{}", exitCode, String.join("\n", lastLines));
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Não encontramos esse vídeo. Confira se o link está certo e se o vídeo é público");
        }
        return YtDlpOutput.parseInfo(List.copyOf(fieldLines));
    }

    /** Baixa para {@code outputDir}, informando o percentual. Bloqueia até terminar. */
    public DownloadResult download(MediaRequest request, Path outputDir, DoubleConsumer onProgress) {
        // Concorrente: a thread leitora ainda pode escrever quando o resultado é montado.
        Deque<String> lastLines = new ConcurrentLinkedDeque<>();
        AtomicReference<String> rejection = new AtomicReference<>();
        int exitCode = runner.run(commands.download(request, outputDir), line -> {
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
