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
 * Aceita apenas URLs http(s) de hosts permitidos. Impede que o yt-dlp seja usado
 * para acessar sites arbitrarios ou redes internas a partir do servidor.
 */
@Component
public class UrlValidator {

    private final List<String> allowedHosts;

    public UrlValidator(AppProperties props) {
        this.allowedHosts = props.allowedHosts().stream()
                .map(h -> h.toLowerCase(Locale.ROOT))
                .toList();
    }

    public String validate(String rawUrl) {
        String url = rawUrl == null ? "" : rawUrl.trim();
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw invalid();
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || host == null
                || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                || !isAllowed(host.toLowerCase(Locale.ROOT))) {
            throw invalid();
        }
        return uri.toString();
    }

    private boolean isAllowed(String host) {
        return allowedHosts.stream().anyMatch(a -> host.equals(a) || host.endsWith("." + a));
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "Informe um link valido do YouTube");
    }
}
