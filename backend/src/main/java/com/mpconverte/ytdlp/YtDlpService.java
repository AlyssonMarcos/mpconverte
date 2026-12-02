package com.mpconverte.ytdlp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.mpconverte.common.ApiException;
import com.mpconverte.config.AppProperties;
import com.mpconverte.download.MediaFormat;

/**
 * Executa o yt-dlp como processo externo. Os argumentos sao passados como lista
 * (sem shell) e a URL vem depois de "--", entao nao ha injecao de opcoes.
 */
@Service
public class YtDlpService {

    private static final Logger log = LoggerFactory.getLogger(YtDlpService.class);
    private static final String NA = "NA";
    private static final String PROGRESS_PREFIX = "MPC_PROGRESS ";
    private static final Pattern PERCENT = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)%");
    private static final long INFO_TIMEOUT_SECONDS = 60;

    private final AppProperties props;

    public YtDlpService(AppProperties props) {
        this.props = props;
    }

    public VideoInfo fetchInfo(String url) {
        List<String> cmd = List.of(
                props.ytdlpBinary(),
                "--skip-download", "--no-playlist", "--playlist-items", "1", "--no-warnings",
                "--print", "%(id)s",
                "--print", "%(title)s",
                "--print", "%(uploader)s",
                "--print", "%(thumbnail)s",
                "--print", "%(duration)s",
                "--", url);

        List<String> lines = new ArrayList<>();
        int exit = run(cmd, null, INFO_TIMEOUT_SECONDS, lines::add);
        if (exit != 0 || lines.size() < 5) {
            log.warn("yt-dlp falhou ao obter info (exit={}): {}", exit, String.join(" | ", lines));
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Nao foi possivel obter informacoes do video. Verifique o link.");
        }
        // As 5 ultimas linhas sao os campos pedidos, na ordem.
        List<String> f = lines.subList(lines.size() - 5, lines.size());
        return new VideoInfo(orNull(f.get(0)), orNull(f.get(1)), orNull(f.get(2)), orNull(f.get(3)),
                parseDuration(f.get(4)));
    }

    /**
     * Baixa a midia para {@code outputDir}. Bloqueia ate terminar.
     *
     * @return ultimas linhas de saida do yt-dlp (para diagnostico em caso de erro)
     */
    public DownloadResult download(String url, MediaFormat format, Integer maxHeight, Path outputDir,
            DoubleConsumer onProgress) {
        List<String> cmd = new ArrayList<>(List.of(
                props.ytdlpBinary(),
                // --no-playlist so vale para links de video dentro de playlist; links de
                // playlist/canal puros baixariam tudo, entao limitamos ao primeiro item.
                "--no-playlist", "--playlist-items", "1", "--newline",
                "--progress-template", "download:" + PROGRESS_PREFIX + "%(progress._percent_str)s",
                "--windows-filenames", "--trim-filenames", "150",
                "-o", "%(title)s.%(ext)s"));

        if (format == MediaFormat.MP3) {
            cmd.addAll(List.of("-f", "ba/b", "-x", "--audio-format", "mp3", "--audio-quality", "0"));
        } else {
            String h = maxHeight == null ? "" : "[height<=" + maxHeight + "]";
            cmd.addAll(List.of(
                    "-f", "bv*" + h + "[ext=mp4]+ba[ext=m4a]/b" + h + "[ext=mp4]/bv*" + h + "+ba/b" + h + "/b",
                    "--merge-output-format", "mp4"));
        }
        cmd.addAll(List.of("--", url));

        // Concorrente: a thread leitora pode ainda estar escrevendo quando lemos o resultado.
        Deque<String> tail = new ConcurrentLinkedDeque<>();
        int exit = run(cmd, outputDir, props.downloadTimeout().toSeconds(), line -> {
            if (line.startsWith(PROGRESS_PREFIX)) {
                Matcher m = PERCENT.matcher(line);
                if (m.find()) {
                    onProgress.accept(Double.parseDouble(m.group(1)));
                }
                return;
            }
            if (tail.size() >= 20) {
                tail.removeFirst();
            }
            tail.addLast(line);
        });
        return new DownloadResult(exit == 0, String.join("\n", tail));
    }

    public record DownloadResult(boolean success, String output) {
    }

    /** Executa o comando, entregando cada linha de saida (stdout+stderr) ao consumer. */
    private int run(List<String> cmd, Path workDir, long timeoutSeconds,
            java.util.function.Consumer<String> onLine) {
        ProcessBuilder pb = new ProcessBuilder(cmd).redirectErrorStream(true);
        if (workDir != null) {
            pb.directory(workDir.toFile());
        }
        pb.environment().put("PYTHONIOENCODING", "utf-8");

        Process process;
        try {
            process = pb.start();
        } catch (IOException e) {
            log.error("Nao foi possivel executar '{}'. O yt-dlp esta instalado?", props.ytdlpBinary(), e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Servico de download indisponivel");
        }

        Thread reader = Thread.ofVirtual().start(() -> {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    onLine.accept(line);
                }
            } catch (IOException ignored) {
                // processo encerrado
            }
        });

        try {
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                kill(process);
                reader.join(TimeUnit.SECONDS.toMillis(5));
                throw new ApiException(HttpStatus.GATEWAY_TIMEOUT, "Tempo limite excedido");
            }
            reader.join(TimeUnit.SECONDS.toMillis(5));
            return process.exitValue();
        } catch (InterruptedException e) {
            kill(process);
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Operacao interrompida");
        }
    }

    /** Encerra o yt-dlp e os filhos dele (ex.: ffmpeg), que nao morrem junto com o pai. */
    private static void kill(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    private static String orNull(String v) {
        return v == null || v.isBlank() || NA.equals(v) ? null : v;
    }

    private static Long parseDuration(String v) {
        try {
            return v == null || NA.equals(v) ? null : Math.round(Double.parseDouble(v));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
