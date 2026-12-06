package com.mpconverte.lookup;

import java.time.Duration;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.mpconverte.common.ApiException;
import com.mpconverte.config.AppProperties;
import com.mpconverte.ytdlp.VideoInfo;
import com.mpconverte.ytdlp.VideoQuality;

/**
 * Limites de duração e tamanho aplicados já na busca, para o usuário saber antes de
 * tentar baixar. O download repete os mesmos limites no yt-dlp.
 */
@Component
public class VideoLimits {

    private final Duration maxDuration;
    private final long maxFileBytes;

    public VideoLimits(AppProperties props) {
        this.maxDuration = props.maxVideoDuration();
        this.maxFileBytes = props.maxFileSize().toBytes();
    }

    /** @return o vídeo só com as qualidades que cabem no limite de tamanho */
    public VideoInfo apply(VideoInfo info) {
        if (info.live()) {
            throw rejected("Transmissões ao vivo não podem ser baixadas. Tente quando a transmissão terminar");
        }
        // Sem duração (comum no Instagram) não dá para checar aqui; o limite de tamanho do download vale.
        if (info.durationSeconds() != null && info.durationSeconds() > maxDuration.toSeconds()) {
            throw rejected("Este vídeo é longo demais. O limite é de " + describe(maxDuration));
        }
        List<VideoQuality> allowed = info.qualities().stream().filter(this::fitsFileSize).toList();
        if (allowed.isEmpty() && !info.qualities().isEmpty()) {
            throw rejected("Este vídeo é grande demais para baixar em qualquer qualidade");
        }
        return info.withQualities(allowed);
    }

    /** Sem tamanho informado, a qualidade fica na lista; o download barra se passar do limite. */
    private boolean fitsFileSize(VideoQuality quality) {
        return quality.approxBytes() == null || quality.approxBytes() <= maxFileBytes;
    }

    /** 3h -> "3 horas", 90m -> "1h30", 45m -> "45 minutos" */
    static String describe(Duration duration) {
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
        if (hours == 0) {
            return minutes + (minutes == 1 ? " minuto" : " minutos");
        }
        if (minutes == 0) {
            return hours + (hours == 1 ? " hora" : " horas");
        }
        return hours + "h" + String.format("%02d", minutes);
    }

    private static ApiException rejected(String message) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, message);
    }
}
