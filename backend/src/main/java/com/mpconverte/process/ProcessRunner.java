package com.mpconverte.process;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.mpconverte.common.ApiException;

/** Executa processos externos, entregando cada linha de saída (stdout + stderr). */
@Component
public class ProcessRunner {

    private static final Logger log = LoggerFactory.getLogger(ProcessRunner.class);
    private static final Duration READER_GRACE = Duration.ofSeconds(5);

    /** @return código de saída do processo */
    public int run(ProcessCommand command, Consumer<String> onLine) {
        Process process = start(command);
        Thread reader = Thread.ofVirtual().start(() -> forwardOutput(process, onLine));
        try {
            if (!process.waitFor(command.timeout().toMillis(), TimeUnit.MILLISECONDS)) {
                kill(process);
                reader.join(READER_GRACE);
                throw new ApiException(HttpStatus.GATEWAY_TIMEOUT, "A operação demorou demais e foi cancelada");
            }
            reader.join(READER_GRACE);
            return process.exitValue();
        } catch (InterruptedException e) {
            kill(process);
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "O servidor está reiniciando. Tente de novo");
        }
    }

    private static Process start(ProcessCommand command) {
        ProcessBuilder builder = new ProcessBuilder(command.args()).redirectErrorStream(true);
        if (command.workDir() != null) {
            builder.directory(command.workDir().toFile());
        }
        builder.environment().put("PYTHONIOENCODING", "utf-8");
        try {
            return builder.start();
        } catch (IOException e) {
            log.error("Não foi possível executar '{}'. Ele está instalado e no PATH?", command.args().getFirst(), e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "O serviço de download está indisponível");
        }
    }

    private static void forwardOutput(Process process, Consumer<String> onLine) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            reader.lines().forEach(onLine);
        } catch (IOException | java.io.UncheckedIOException ignored) {
            // O processo foi encerrado e a saída fechou.
        }
    }

    /** Encerra o processo e os filhos dele (ex.: ffmpeg), que não morrem junto com o pai. */
    private static void kill(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }
}
