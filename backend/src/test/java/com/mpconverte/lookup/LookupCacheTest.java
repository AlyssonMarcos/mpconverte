package com.mpconverte.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mpconverte.ytdlp.VideoInfo;

class LookupCacheTest {

    private static final VideoInfo INFO = new VideoInfo("jNQXAC9IVRw", "Me at the zoo", null, null, 19L, List.of(), false);

    /** Relógio que o teste pode adiantar. */
    private static final class TestClock extends Clock {
        Instant now = Instant.parse("2026-12-02T10:00:00Z");

        @Override public Instant instant() { return now; }
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
    }

    private final TestClock clock = new TestClock();
    private final LookupCache cache = new LookupCache(clock);

    @Test
    void linksDiferentesDoMesmoVideoUsamOMesmoCache() {
        cache.put("https://www.youtube.com/watch?v=jNQXAC9IVRw", INFO);

        assertThat(cache.get("https://youtu.be/jNQXAC9IVRw?si=x")).contains(INFO);
    }

    @Test
    void expiraDepoisDoTtl() {
        cache.put("https://youtu.be/jNQXAC9IVRw", INFO);
        clock.now = clock.now.plus(LookupCache.TTL).plusSeconds(1);

        assertThat(cache.get("https://youtu.be/jNQXAC9IVRw")).isEmpty();
    }

    @Test
    void descartaOsMaisAntigosAcimaDoLimite() {
        for (int i = 0; i <= LookupCache.MAX_ENTRIES; i++) {
            cache.put("https://youtu.be/" + String.format("%011d", i), INFO);
        }

        assertThat(cache.get("https://youtu.be/" + String.format("%011d", 0))).isEmpty();
        assertThat(cache.get("https://youtu.be/" + String.format("%011d", LookupCache.MAX_ENTRIES))).isPresent();
    }

    @Test
    void playlistNaoEntraNoCache() {
        cache.put("https://www.youtube.com/playlist?list=PLxyz", INFO);

        assertThat(cache.get("https://www.youtube.com/playlist?list=PLxyz")).isEmpty();
    }
}
