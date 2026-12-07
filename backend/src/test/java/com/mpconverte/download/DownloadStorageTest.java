package com.mpconverte.download;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import com.mpconverte.config.AppProperties;

class DownloadStorageTest {

    @TempDir
    Path root;

    private DownloadStorage storageAt(Path dir) throws IOException {
        return new DownloadStorage(new AppProperties(
                "yt-dlp", dir, 1, Duration.ofMinutes(1), Duration.ofMinutes(1), List.of("youtu.be"), Duration.ofHours(3), DataSize.ofGigabytes(4), null));
    }

    @Test
    void apagaSoPastasDeJobsDaExecucaoAnterior() throws IOException {
        Path leftover = Files.createDirectories(root.resolve(UUID.randomUUID().toString()));
        Path unrelated = Files.createDirectories(root.resolve("nao-e-job"));

        storageAt(root);

        assertThat(leftover).doesNotExist();
        assertThat(unrelated).exists();
    }

    @Test
    void encontraOMaiorArquivoIgnorandoParciais() throws IOException {
        DownloadStorage storage = storageAt(root);
        Path dir = storage.createJobDir("job");
        Files.write(dir.resolve("audio.m4a"), new byte[10]);
        Files.write(dir.resolve("video.mp4"), new byte[100]);
        Files.write(dir.resolve("enorme.mp4.part"), new byte[1000]);

        assertThat(storage.findOutput("job")).contains(dir.resolve("video.mp4"));
    }

    @Test
    void deleteRemoveAPastaDoJob() throws IOException {
        DownloadStorage storage = storageAt(root);
        Path dir = storage.createJobDir("job");
        Files.write(dir.resolve("video.mp4"), new byte[1]);

        storage.delete("job");

        assertThat(dir).doesNotExist();
    }
}
