package com.mpconverte.config;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String ytdlpBinary,
        Path downloadDir,
        int maxConcurrentDownloads,
        Duration downloadTimeout,
        Duration fileTtl,
        List<String> allowedHosts) {
}
