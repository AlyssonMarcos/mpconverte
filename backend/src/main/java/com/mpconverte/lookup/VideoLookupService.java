package com.mpconverte.lookup;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.mpconverte.common.ApiException;
import com.mpconverte.ytdlp.VideoInfo;
import com.mpconverte.ytdlp.YtDlpService;

import jakarta.annotation.PreDestroy;

/**
 * Buscas de informações de vídeo em segundo plano, para o site mostrar o progresso.
 * O número de buscas simultâneas é limitado: cada uma abre um processo do yt-dlp.
 */
@Service
public class VideoLookupService {

    private static final Logger log = LoggerFactory.getLogger(VideoLookupService.class);
    private static final int MAX_CONCURRENT_LOOKUPS = 4;
    private static final int MAX_QUEUED_LOOKUPS = 40;
    private static final int STARTED_PERCENT = 5;
    /** O site busca o resultado assim que fica pronto; depois disso o registro só ocupa memória. */
    private static final Duration RESULT_TTL = Duration.ofMinutes(5);

    private final Map<String, VideoLookup> lookups = new ConcurrentHashMap<>();
    private final YtDlpService ytDlp;
    private final VideoLimits limits;
    private final LookupCache cache;
    private final ExecutorService executor = new ThreadPoolExecutor(
            MAX_CONCURRENT_LOOKUPS, MAX_CONCURRENT_LOOKUPS, 0L, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(MAX_QUEUED_LOOKUPS));

    public VideoLookupService(YtDlpService ytDlp, VideoLimits limits, LookupCache cache) {
        this.ytDlp = ytDlp;
        this.limits = limits;
        this.cache = cache;
    }

    /** @param url link já validado */
    public VideoLookup start(String url) {
        VideoLookup lookup = new VideoLookup(url);
        lookups.put(lookup.getId(), lookup);
        Optional<VideoInfo> cached = cache.get(url);
        if (cached.isPresent()) {
            lookup.complete(cached.get());
            return lookup;
        }
        // O yt-dlp leva alguns segundos para iniciar antes da primeira etapa; a barra
        // já começa andando para mostrar que a busca foi aceita.
        lookup.reportProgress(STARTED_PERCENT);
        try {
            executor.submit(() -> process(lookup));
        } catch (RejectedExecutionException e) {
            lookups.remove(lookup.getId());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Muitas buscas em andamento. Tente de novo em alguns segundos");
        }
        return lookup;
    }

    public VideoLookup get(String id) {
        return Optional.ofNullable(lookups.get(id))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Esta busca expirou. Busque o vídeo de novo"));
    }

    @Scheduled(fixedDelayString = "PT1M")
    public void removeExpiredLookups() {
        Instant expiredBefore = Instant.now().minus(RESULT_TTL);
        lookups.values().removeIf(lookup -> lookup.isFinishedBefore(expiredBefore));
    }

    private void process(VideoLookup lookup) {
        try {
            VideoInfo info = limits.apply(ytDlp.fetchInfo(lookup.getUrl(), lookup::reportProgress));
            cache.put(lookup.getUrl(), info);
            lookup.complete(info);
        } catch (ApiException e) {
            lookup.fail(e.getMessage());
        } catch (Exception e) {
            log.error("Erro na busca {}", lookup.getId(), e);
            lookup.fail("Erro interno ao buscar o vídeo");
        }
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }
}
