package com.mpconverte.download;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.mpconverte.config.AppProperties;

/** Pastas temporárias dos downloads: uma por job, com o nome do id do job. */
@Component
public class DownloadStorage {

    private static final Logger log = LoggerFactory.getLogger(DownloadStorage.class);
    private static final String PARTIAL_SUFFIX = ".part";

    private final Path root;

    public DownloadStorage(AppProperties props) throws IOException {
        this.root = props.downloadDir();
        Files.createDirectories(root);
        deleteLeftoversFromPreviousRun();
    }

    public Path createJobDir(String jobId) throws IOException {
        return Files.createDirectories(jobDir(jobId));
    }

    /** O arquivo final do job. Se sobrar mais de um, o maior é o resultado da junção/conversão. */
    public Optional<Path> findOutput(String jobId) throws IOException {
        try (Stream<Path> files = Files.list(jobDir(jobId))) {
            return files.filter(Files::isRegularFile)
                    .filter(p -> !p.getFileName().toString().endsWith(PARTIAL_SUFFIX))
                    .max(Comparator.comparingLong(p -> p.toFile().length()));
        }
    }

    /** Espaço livre no disco dos downloads. */
    public long usableSpace() throws IOException {
        return Files.getFileStore(root).getUsableSpace();
    }

    public void delete(String jobId) {
        deleteRecursively(jobDir(jobId));
    }

    private Path jobDir(String jobId) {
        return root.resolve(jobId);
    }

    /**
     * Os jobs ficam só em memória, então pastas de uma execução anterior nunca seriam
     * limpas. Apaga apenas subpastas com nome de UUID (as criadas por esta classe).
     */
    private void deleteLeftoversFromPreviousRun() throws IOException {
        try (Stream<Path> children = Files.list(root)) {
            children.filter(Files::isDirectory)
                    .filter(p -> isUuid(p.getFileName().toString()))
                    .forEach(DownloadStorage::deleteRecursively);
        }
    }

    private static boolean isUuid(String name) {
        try {
            return UUID.fromString(name).toString().equals(name);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static void deleteRecursively(Path dir) {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException e) {
            log.warn("Não foi possível apagar {}", dir, e);
        }
    }
}
