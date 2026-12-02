package com.mpconverte.ytdlp;

import java.util.List;

/**
 * @param qualities qualidades de vídeo disponíveis, da maior para a menor (pode ser vazia
 *                  quando o YouTube não informa as resoluções)
 */
public record VideoInfo(
        String id,
        String title,
        String uploader,
        String thumbnail,
        Long durationSeconds,
        List<VideoQuality> qualities) {

    public VideoInfo {
        qualities = qualities == null ? List.of() : List.copyOf(qualities);
    }

    public VideoInfo withQualities(List<VideoQuality> newQualities) {
        return new VideoInfo(id, title, uploader, thumbnail, durationSeconds, newQualities);
    }
}
