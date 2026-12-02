package com.mpconverte.media;

import java.util.Objects;
import java.util.Set;

import org.springframework.http.HttpStatus;

import com.mpconverte.common.ApiException;

/**
 * O que baixar: um link já validado, o formato e, para vídeo, a altura máxima
 * (nula = melhor qualidade disponível).
 */
public record MediaRequest(String url, MediaFormat format, Integer maxHeight) {

    public static final Set<Integer> ALLOWED_HEIGHTS = Set.of(360, 480, 720, 1080, 1440, 2160);

    public MediaRequest {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(format, "format");
        if (format == MediaFormat.MP3) {
            maxHeight = null;
        } else if (maxHeight != null && !ALLOWED_HEIGHTS.contains(maxHeight)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Qualidade inválida");
        }
    }
}
