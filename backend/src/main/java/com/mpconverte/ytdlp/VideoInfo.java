package com.mpconverte.ytdlp;

public record VideoInfo(
        String id,
        String title,
        String uploader,
        String thumbnail,
        Long durationSeconds) {
}
