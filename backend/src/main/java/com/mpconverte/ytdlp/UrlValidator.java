package com.mpconverte.ytdlp;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.mpconverte.common.ApiException;
import com.mpconverte.config.AppProperties;

/**
 * Aceita apenas URLs http(s) de hosts permitidos (e subdomínios). Impede que o yt-dlp
 * seja usado para acessar sites arbitrários ou a rede interna a partir do servidor.
 */
@Component
public class UrlValidator {

    private final List<String> allowedHosts;

    public UrlValidator(AppProperties props) {
        this.allowedHosts = props.allowedHosts().stream()
                .map(host -> host.toLowerCase(Locale.ROOT))
                .toList();
    }

    /** @return a URL normalizada, pronta para o yt-dlp */
    public String validate(String rawUrl) {
        URI uri = parse(rawUrl);
        if (!isHttp(uri.getScheme()) || !isAllowedHost(uri.getHost())) {
            throw invalidUrl();
        }
        return uri.toString();
    }

    private static URI parse(String rawUrl) {
        try {
            return new URI(rawUrl == null ? "" : rawUrl.trim());
        } catch (URISyntaxException e) {
            throw invalidUrl();
        }
    }

    private static boolean isHttp(String scheme) {
        return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
    }

    private boolean isAllowedHost(String host) {
        if (host == null) {
            return false;
        }
        String normalized = host.toLowerCase(Locale.ROOT);
        return allowedHosts.stream()
                .anyMatch(allowed -> normalized.equals(allowed) || normalized.endsWith("." + allowed));
    }

    private static ApiException invalidUrl() {
        return new ApiException(HttpStatus.BAD_REQUEST, "Cole um link de vídeo do YouTube, Facebook ou Instagram");
    }
}
