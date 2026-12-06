package com.mpconverte.ytdlp;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonProperty;

import tools.jackson.databind.json.JsonMapper;

/** Monta a lista de qualidades a partir dos formatos informados pelo yt-dlp. */
final class VideoQualities {

    /** Abaixo disso não vale a pena oferecer. */
    private static final int MIN_RESOLUTION = 144;
    private static final String NO_CODEC = "none";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** Formato como o yt-dlp imprime (só os campos pedidos em {@link YtDlpCommands#INFO_FIELDS}). */
    record Format(
            Integer width,
            Integer height,
            String vcodec,
            String acodec,
            String ext,
            Long filesize,
            @JsonProperty("filesize_approx") Long filesizeApprox) {

        boolean isVideo() {
            // Codec ausente (null) é desconhecido, não "sem vídeo": alguns sites não informam.
            return height != null && !NO_CODEC.equals(vcodec);
        }

        boolean isAudioOnly() {
            return NO_CODEC.equals(vcodec) && acodec != null && !NO_CODEC.equals(acodec);
        }

        boolean isMp4Family() {
            return "mp4".equals(ext) || "m4a".equals(ext);
        }

        boolean isH264() {
            return vcodec != null && vcodec.startsWith("avc1");
        }

        /** Lado menor: 1080 tanto em 1920x1080 quanto em 1080x1920 (vertical). */
        int resolution() {
            return width == null ? height : Math.min(width, height);
        }

        Long size() {
            return filesize != null ? filesize : filesizeApprox;
        }
    }

    private VideoQualities() {
    }

    static List<VideoQuality> fromJson(String json) {
        if (json == null || json.isBlank() || "NA".equals(json)) {
            return List.of();
        }
        return from(List.of(JSON.readValue(json, Format[].class)));
    }

    static List<VideoQuality> from(List<Format> formats) {
        Long audioBytes = bestAudioSize(formats).orElse(null);
        Map<Integer, List<Format>> byResolution = formats.stream()
                .filter(Format::isVideo)
                .filter(format -> format.resolution() >= MIN_RESOLUTION)
                .collect(Collectors.groupingBy(Format::resolution));

        return byResolution.entrySet().stream()
                .map(entry -> toQuality(entry.getKey(), entry.getValue(), audioBytes))
                .sorted(Comparator.comparingInt(VideoQuality::resolution).reversed())
                .toList();
    }

    private static VideoQuality toQuality(int resolution, List<Format> formats, Long audioBytes) {
        int maxHeight = formats.stream().mapToInt(Format::height).max().orElse(resolution);
        Long videoBytes = videoSize(formats).orElse(null);
        Long total = videoBytes == null ? null : videoBytes + Objects.requireNonNullElse(audioBytes, 0L);
        return new VideoQuality(resolution, maxHeight, total);
    }

    /** Segue a mesma preferência do download: H.264, depois outro mp4, depois qualquer formato. */
    private static Optional<Long> videoSize(List<Format> formats) {
        return largestSize(formats.stream().filter(Format::isH264).toList())
                .or(() -> largestSize(formats.stream().filter(Format::isMp4Family).toList()))
                .or(() -> largestSize(formats));
    }

    /** O download junta o melhor áudio m4a; é ele que entra na soma. */
    private static Optional<Long> bestAudioSize(List<Format> formats) {
        return largestSize(formats.stream().filter(Format::isAudioOnly).filter(Format::isMp4Family).toList());
    }

    private static Optional<Long> largestSize(List<Format> formats) {
        return formats.stream().map(Format::size).filter(Objects::nonNull).max(Long::compare);
    }
}
