package com.mpconverte.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class VideoIdsTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "https://www.youtube.com/watch?v=jNQXAC9IVRw",
            "https://www.youtube.com/watch?feature=share&v=jNQXAC9IVRw&t=10",
            "https://youtu.be/jNQXAC9IVRw?si=abc",
            "https://www.youtube.com/shorts/jNQXAC9IVRw",
            "https://www.youtube.com/embed/jNQXAC9IVRw",
            "https://www.youtube.com/live/jNQXAC9IVRw",
            "https://music.youtube.com/watch?v=jNQXAC9IVRw&list=RD123"
    })
    void extraiOMesmoIdDeQualquerFormatoDeLink(String url) {
        assertThat(VideoIds.fromUrl(url)).contains("jNQXAC9IVRw");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://www.youtube.com/playlist?list=PLxyz",
            "https://www.youtube.com/@canal",
            "https://www.youtube.com/watch?v=curto",
            "https://www.facebook.com/share/v/jNQXAC9IVRw/",
            "https://www.facebook.com/watch/?v=12345678901",
            "https://youtube.com:x@facebook.com/watch?v=jNQXAC9IVRw",
            "https://www.instagram.com/reel/Chunk8-jurw/"
    })
    void linksSemVideoNaoTemId(String url) {
        assertThat(VideoIds.fromUrl(url)).isEmpty();
    }
}
