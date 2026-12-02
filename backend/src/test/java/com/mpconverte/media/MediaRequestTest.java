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
    void mp4AceitaQualidadePermitidaOuNula() {
        assertThat(new MediaRequest(URL, MediaFormat.MP4, 720).maxHeight()).isEqualTo(720);
        assertThat(new MediaRequest(URL, MediaFormat.MP4, null).maxHeight()).isNull();
    }

    @Test
    void mp4RecusaQualidadeForaDaLista() {
        assertThatThrownBy(() -> new MediaRequest(URL, MediaFormat.MP4, 999))
                .isInstanceOf(ApiException.class);
    }
}
