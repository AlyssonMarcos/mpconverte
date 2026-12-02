package com.mpconverte.process;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * Um processo externo a executar.
 *
 * @param args      executável seguido dos argumentos (sem shell)
 * @param workDir   pasta de trabalho, ou nula para herdar a atual
 * @param timeout   tempo máximo antes de o processo ser encerrado
 */
public record ProcessCommand(List<String> args, Path workDir, Duration timeout) {

    public ProcessCommand {
        args = List.copyOf(args);
    }
}
