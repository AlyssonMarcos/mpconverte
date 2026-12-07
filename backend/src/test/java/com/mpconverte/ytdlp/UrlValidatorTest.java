package com.mpconverte.ytdlp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.util.unit.DataSize;

import com.mpconverte.common.ApiException;
import com.mpconverte.config.AppProperties;

class UrlValidatorTest {

    private final UrlValidator validator = new UrlValidator(new AppProperties(
            "yt-dlp", Path.of("tmp"), 1, Duration.ofMinutes(1), Duration.ofMinutes(1),
            List.of("youtube.com", "youtu.be"), Duration.ofHours(3), DataSize.ofGigabytes(4), null));

    @ParameterizedTest
    @ValueSource(strings = {
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ",
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ",
            "  https://music.youtube.com/watch?v=abc  "
    })
    void aceitaLinksDoYoutube(String url) {
        assertThat(validator.validate(url)).startsWith("https://");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "nao e url",
            "ftp://youtube.com/x",
            "https://evilyoutube.com/watch?v=x",
            "https://youtube.com.evil.com/watch?v=x",
            "http://169.254.169.254/latest/meta-data",
            "file:///etc/passwd",
            "--exec rm"
    })
    void rejeitaOutrosLinks(String url) {
        assertThatThrownBy(() -> validator.validate(url)).isInstanceOf(ApiException.class);
    }

    @Test
    void rejeitaNulo() {
        assertThatThrownBy(() -> validator.validate(null)).isInstanceOf(ApiException.class);
    }
}
