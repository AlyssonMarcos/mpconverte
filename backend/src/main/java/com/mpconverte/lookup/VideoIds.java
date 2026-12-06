package com.mpconverte.lookup;

import java.net.URI;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extrai o ID de 11 caracteres de um link de vídeo do YouTube, para usar como chave de cache (outros sites ficam sem cache). */
final class VideoIds {

    private static final String ID = "([A-Za-z0-9_-]{11})";
    /** watch?v=ID, youtu.be/ID, /shorts/ID, /embed/ID, /live/ID, /v/ID */
    private static final Pattern VIDEO_ID = Pattern.compile(
            "(?:[?&]v=|youtu\\.be/|/shorts/|/embed/|/live/|/v/)" + ID + "(?![A-Za-z0-9_-])");
    /** Só links do YouTube: outros sites (ex.: facebook.com/share/v/...) poderiam gerar um ID igual. */
    private static final Pattern YOUTUBE_HOST =
            Pattern.compile("(?i)(?:.+\\.)?(?:youtube\\.com|youtu\\.be|youtube-nocookie\\.com)");

    private VideoIds() {
    }

    /** Vazio para links sem vídeo (playlist, canal) e de outros sites: esses não entram no cache. */
    static Optional<String> fromUrl(String url) {
        String host = URI.create(url).getHost();
        if (host == null || !YOUTUBE_HOST.matcher(host).matches()) {
            return Optional.empty();
        }
        Matcher matcher = VIDEO_ID.matcher(url);
        return matcher.find() ? Optional.of(matcher.group(1)) : Optional.empty();
    }
}
