package com.mpconverte.config;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * @param maxVideoDuration vídeos mais longos que isso são recusados (protege o disco e a fila)
 * @param maxFileSize      tamanho máximo de cada arquivo baixado; qualidades maiores somem da lista
 * @param cookiesFile      cookies (formato Netscape) usados só na segunda tentativa, quando o site pede login; vazio desliga
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String ytdlpBinary,
        Path downloadDir,
        int maxConcurrentDownloads,
        Duration downloadTimeout,
        Duration fileTtl,
        List<String> allowedHosts,
        Duration maxVideoDuration,
        DataSize maxFileSize,
        String cookiesFile) {
}
