package com.mpconverte.ytdlp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.mpconverte.process.ProcessRunner;

/**
 * Atualiza o yt-dlp uma vez por dia. O docker-entrypoint.sh só atualiza quando o
 * container sobe, e o container pode ficar semanas no ar; quando o YouTube muda,
 * uma versão antiga faz todas as buscas falharem.
 *
 * Os downloads em andamento não são afetados: o yt-dlp grava a versão nova ao lado
 * e troca o arquivo, e os processos já abertos seguem com a antiga.
 */
@Component
class YtDlpUpdater {

    private static final Logger log = LoggerFactory.getLogger(YtDlpUpdater.class);

    private final YtDlpCommands commands;
    private final ProcessRunner runner;
    /** Ligado no container (Dockerfile/docker-compose); desligado em homologação. */
    private final boolean enabled;

    YtDlpUpdater(YtDlpCommands commands, ProcessRunner runner,
            @Value("${YTDLP_AUTO_UPDATE:false}") boolean enabled) {
        this.commands = commands;
        this.runner = runner;
        this.enabled = enabled;
    }

    @Scheduled(cron = "${app.ytdlp-update-cron}", zone = "America/Sao_Paulo")
    void update() {
        if (!enabled) {
            return;
        }
        try {
            int exitCode = runner.run(commands.update(), line -> log.info("yt-dlp -U: {}", line));
            if (exitCode != 0) {
                log.warn("A atualização do yt-dlp terminou com código {}", exitCode);
            }
        } catch (RuntimeException e) {
            log.warn("Não foi possível atualizar o yt-dlp; seguindo com a versão atual", e);
        }
    }
}
