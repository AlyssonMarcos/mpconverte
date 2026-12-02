package com.mpconverte.api.dto;

import com.mpconverte.media.MediaFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * @param quality altura máxima do vídeo (ex.: 720). Nula = melhor qualidade. Ignorada para MP3.
 */
public record DownloadRequest(@NotBlank String url, @NotNull MediaFormat format, Integer quality) {
}
