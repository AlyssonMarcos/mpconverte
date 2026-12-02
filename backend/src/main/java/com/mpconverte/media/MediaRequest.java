package com.mpconverte.media;

import java.util.Objects;

import org.springframework.http.HttpStatus;

import com.mpconverte.common.ApiException;

/**
 * O que baixar: um link já validado, o formato e, para vídeo, a altura máxima
 * (nula = melhor qualidade disponível). A altura vem da lista de qualidades do
 * próprio vídeo, então aceita qualquer valor na faixa que o YouTube oferece,
 * inclusive vídeos verticais (1080x1920 pede altura 1920).
 */
public record MediaRequest(String url, MediaFormat format, Integer maxHeight) {

    public static final int MIN_HEIGHT = 144;
    public static final int MAX_HEIGHT = 4320;

    public MediaRequest {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(format, "format");
        if (format == MediaFormat.MP3) {
            maxHeight = null;
        } else if (maxHeight != null && (maxHeight < MIN_HEIGHT || maxHeight > MAX_HEIGHT)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Qualidade inválida");
        }
    }
}
