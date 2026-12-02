package com.mpconverte.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.mpconverte.common.ApiException;

class MediaRequestTest {

    private static final String URL = "https://youtu.be/abc";

    @Test
    void mp3IgnoraAQualidade() {
        assertThat(new MediaRequest(URL, MediaFormat.MP3, 9999).maxHeight()).isNull();
    }

    @Test
    void mp4AceitaQualquerAlturaDaFaixaOuNula() {
        assertThat(new MediaRequest(URL, MediaFormat.MP4, 144).maxHeight()).isEqualTo(144);
        assertThat(new MediaRequest(URL, MediaFormat.MP4, 1920).maxHeight()).isEqualTo(1920);
        assertThat(new MediaRequest(URL, MediaFormat.MP4, null).maxHeight()).isNull();
    }

    @Test
    void mp4RecusaAlturaForaDaFaixa() {
        assertThatThrownBy(() -> new MediaRequest(URL, MediaFormat.MP4, 100)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> new MediaRequest(URL, MediaFormat.MP4, 9999)).isInstanceOf(ApiException.class);
    }
}
