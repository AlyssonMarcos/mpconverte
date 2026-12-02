package com.mpconverte.lookup;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extrai o ID de 11 caracteres de um link de vídeo do YouTube, para usar como chave de cache. */
final class VideoIds {

    private static final String ID = "([A-Za-z0-9_-]{11})";
    /** watch?v=ID, youtu.be/ID, /shorts/ID, /embed/ID, /live/ID, /v/ID */
    private static final Pattern VIDEO_ID = Pattern.compile(
            "(?:[?&]v=|youtu\\.be/|/shorts/|/embed/|/live/|/v/)" + ID + "(?![A-Za-z0-9_-])");

    private VideoIds() {
    }

    /** Vazio para links sem vídeo, como playlist ou canal: esses não entram no cache. */
    static Optional<String> fromUrl(String url) {
        Matcher matcher = VIDEO_ID.matcher(url);
        return matcher.find() ? Optional.of(matcher.group(1)) : Optional.empty();
    }
}
