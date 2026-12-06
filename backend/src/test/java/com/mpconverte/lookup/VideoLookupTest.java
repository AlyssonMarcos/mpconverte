package com.mpconverte.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mpconverte.ytdlp.VideoInfo;

class VideoLookupTest {

    private final VideoLookup lookup = new VideoLookup("https://youtu.be/abc");

    @Test
    void progressoNuncaVoltaParaTras() {
        lookup.reportProgress(50);
        lookup.reportProgress(35);

        assertThat(lookup.getProgress()).isEqualTo(50);
    }

    @Test
    void aoTerminarFica100ENaoMudaMais() {
        VideoInfo info = new VideoInfo("abc", "Título", null, null, 10L, List.of(), false);
        lookup.complete(info);
        lookup.reportProgress(20);

        assertThat(lookup.getStatus()).isEqualTo(LookupStatus.DONE);
        assertThat(lookup.getProgress()).isEqualTo(100);
        assertThat(lookup.getInfo()).isEqualTo(info);
    }

    @Test
    void falhaGuardaAMensagem() {
        lookup.fail("Não encontramos esse vídeo");

        assertThat(lookup.getStatus()).isEqualTo(LookupStatus.ERROR);
        assertThat(lookup.getError()).isEqualTo("Não encontramos esse vídeo");
        assertThat(lookup.isFinished()).isTrue();
    }
}
