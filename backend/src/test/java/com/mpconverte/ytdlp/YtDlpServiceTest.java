package com.mpconverte.ytdlp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import com.mpconverte.common.ApiException;
import com.mpconverte.config.AppProperties;

class YtDlpServiceTest {

    private static final String LOGIN_ERROR =
            "ERROR: [youtube] abc: Sign in to confirm you're not a bot. Use --cookies-from-browser or --cookies";

    @TempDir
    Path dir;

    private YtDlpService serviceWithCookies(String cookiesFile) {
        return new YtDlpService(null, null, new AppProperties("yt-dlp", dir, 1, Duration.ofMinutes(1),
                Duration.ofMinutes(1), List.of("youtu.be"), Duration.ofHours(1), DataSize.ofGigabytes(4), cookiesFile));
    }

    private Path cookiesFile() throws IOException {
        return Files.writeString(dir.resolve("cookies.txt"), "# Netscape HTTP Cookie File\n");
    }

    @Test
    void naoUsaCookiesQuandoAPrimeiraTentativaFunciona() throws IOException {
        List<Path> attempts = new ArrayList<>();
        String result = serviceWithCookies(cookiesFile().toString())
                .retryWithCookies(c -> { attempts.add(c); return "ok"; }, s -> s);

        assertThat(result).isEqualTo("ok");
        assertThat(attempts).containsExactly((Path) null);
    }

    @Test
    void repeteComCopiaTemporariaQuandoPedeLoginEApagaDepois() throws IOException {
        Path original = cookiesFile();
        List<Path> attempts = new ArrayList<>();
        String result = serviceWithCookies(original.toString()).retryWithCookies(c -> {
            attempts.add(c);
            if (c == null) {
                return LOGIN_ERROR;
            }
            assertThat(c).isNotEqualTo(original).exists();
            return "ok";
        }, s -> s);

        assertThat(result).isEqualTo("ok");
        assertThat(attempts).hasSize(2);
        assertThat(attempts.get(1)).doesNotExist();
        assertThat(original).exists();
    }

    @Test
    void naoRepeteQuandoOErroNaoEDeLogin() throws IOException {
        List<Path> attempts = new ArrayList<>();
        String result = serviceWithCookies(cookiesFile().toString())
                .retryWithCookies(c -> { attempts.add(c); return "ERROR: Video unavailable"; }, s -> s);

        assertThat(result).isEqualTo("ERROR: Video unavailable");
        assertThat(attempts).hasSize(1);
    }

    @Test
    void semCookiesConfiguradosDevolveOErroOriginal() {
        for (String cookies : new String[] {null, "", dir.resolve("faltando.txt").toString()}) {
            List<Path> attempts = new ArrayList<>();
            String result = serviceWithCookies(cookies)
                    .retryWithCookies(c -> { attempts.add(c); return LOGIN_ERROR; }, s -> s);

            assertThat(result).isEqualTo(LOGIN_ERROR);
            assertThat(attempts).hasSize(1);
        }
    }

    @Test
    void mesmoComCookiesPedindoLoginAvisaQueEPrivado() throws IOException {
        List<Path> attempts = new ArrayList<>();
        YtDlpService service = serviceWithCookies(cookiesFile().toString());

        assertThatThrownBy(() -> service.retryWithCookies(c -> { attempts.add(c); return LOGIN_ERROR; },
                s -> s))
                .isInstanceOf(ApiException.class)
                .hasMessage(YtDlpService.LOGIN_REQUIRED_MESSAGE);
        assertThat(attempts.get(1)).doesNotExist();
    }

    @Test
    void avisaCookiesVencidosSoQuandoNaoEVideoPrivadoOuDeMembros() throws IOException {
        String privado = "ERROR: [youtube] abc: Private video. Sign in if you've been granted access to this video."
                + " Use --cookies-from-browser or --cookies for the authentication.";
        String membros = "ERROR: [youtube] abc: Join this channel to get access to members-only content like this video";
        for (String erro : new String[] {privado, membros}) {
            YtDlpService service = serviceWithCookies(cookiesFile().toString());
            assertThatThrownBy(() -> service.retryWithCookies(c -> erro, s -> s)).isInstanceOf(ApiException.class);
            // Se o aviso não saiu, ainda dá para registrar agora.
            assertThat(service.warnCookiesExpired(System.currentTimeMillis())).isTrue();
        }

        YtDlpService service = serviceWithCookies(cookiesFile().toString());
        assertThatThrownBy(() -> service.retryWithCookies(c -> LOGIN_ERROR, s -> s)).isInstanceOf(ApiException.class);
        assertThat(service.warnCookiesExpired(System.currentTimeMillis())).isFalse();
    }

    @Test
    void avisoDeCookiesVencidosNoMaximoUmPorHora() {
        YtDlpService service = serviceWithCookies(null);
        long now = System.currentTimeMillis();
        long hour = Duration.ofHours(1).toMillis();

        assertThat(service.warnCookiesExpired(now)).isTrue();
        assertThat(service.warnCookiesExpired(now + 1)).isFalse();
        assertThat(service.warnCookiesExpired(now + hour - 1)).isFalse();
        assertThat(service.warnCookiesExpired(now + hour)).isTrue();
    }

    @Test
    void copiaTemporariaTemOMesmoConteudoENaoEOOriginal() throws IOException {
        Path original = cookiesFile();
        Path copy = YtDlpService.copyCookies(original.toString());
        try {
            assertThat(copy).isNotEqualTo(original).hasSameTextualContentAs(original);
        } finally {
            Files.deleteIfExists(copy);
        }
    }

    @Test
    void arquivoAusenteOuVazioNaoGeraCopia() {
        assertThat(YtDlpService.copyCookies(null)).isNull();
        assertThat(YtDlpService.copyCookies(" ")).isNull();
        assertThat(YtDlpService.copyCookies(dir.resolve("faltando.txt").toString())).isNull();
    }
}
