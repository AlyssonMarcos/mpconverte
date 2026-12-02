package com.mpconverte.ytdlp;

/**
 * Uma qualidade de vídeo que pode ser baixada.
 *
 * @param resolution    lado menor do vídeo, como se fala ("1080" em 1080p), inclusive em vídeo vertical
 * @param maxHeight     altura a pedir no download (em vídeo vertical é maior que a resolução)
 * @param approxBytes   tamanho aproximado do MP4 final (vídeo + áudio), ou nulo se o YouTube não informar
 */
public record VideoQuality(int resolution, int maxHeight, Long approxBytes) {
}
