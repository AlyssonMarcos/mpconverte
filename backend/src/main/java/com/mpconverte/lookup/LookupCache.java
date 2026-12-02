package com.mpconverte.lookup;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.mpconverte.ytdlp.VideoInfo;

/**
 * Guarda o resultado das buscas por ID do vídeo: a segunda busca do mesmo vídeo responde
 * na hora, sem abrir o yt-dlp. Só guarda título, miniatura e qualidades (nada que expire
 * rápido como os links de download), e descarta os mais antigos acima do limite.
 */
@Component
public class LookupCache {

    static final Duration TTL = Duration.ofMinutes(15);
    static final int MAX_ENTRIES = 500;

    private record CachedInfo(VideoInfo info, Instant expiresAt) {
    }

    private final Clock clock;
    /** Ordem de acesso: o primeiro é o usado há mais tempo, removido quando passa do limite. */
    private final Map<String, CachedInfo> entries = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CachedInfo> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    @Autowired
    public LookupCache() {
        this(Clock.systemUTC());
    }

    LookupCache(Clock clock) {
        this.clock = clock;
    }

    public synchronized Optional<VideoInfo> get(String url) {
        return VideoIds.fromUrl(url).flatMap(id -> {
            CachedInfo entry = entries.get(id);
            if (entry == null) {
                return Optional.empty();
            }
            if (clock.instant().isAfter(entry.expiresAt())) {
                entries.remove(id);
                return Optional.empty();
            }
            return Optional.of(entry.info());
        });
    }

    public synchronized void put(String url, VideoInfo info) {
        VideoIds.fromUrl(url).ifPresent(id -> entries.put(id, new CachedInfo(info, clock.instant().plus(TTL))));
    }
}
