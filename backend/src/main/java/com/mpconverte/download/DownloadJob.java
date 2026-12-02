package com.mpconverte.download;

import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

/** Estado de um download em andamento. Atualizado pela thread do worker e lido pela API. */
public class DownloadJob {

    private final String id = UUID.randomUUID().toString();
    private final String url;
    private final MediaFormat format;
    private final Integer maxHeight;
    private final Instant createdAt = Instant.now();

    private volatile JobStatus status = JobStatus.QUEUED;
    private volatile double progress;
    private volatile Path file;
    private volatile String error;
    private volatile Instant finishedAt;

    public DownloadJob(String url, MediaFormat format, Integer maxHeight) {
        this.url = url;
        this.format = format;
        this.maxHeight = maxHeight;
    }

    public String getId() { return id; }
    public String getUrl() { return url; }
    public MediaFormat getFormat() { return format; }
    public Integer getMaxHeight() { return maxHeight; }
    public Instant getCreatedAt() { return createdAt; }
    public JobStatus getStatus() { return status; }
    public double getProgress() { return progress; }
    public Path getFile() { return file; }
    public String getError() { return error; }
    /** Momento em que o job terminou (DONE ou ERROR); nulo enquanto esta em andamento. */
    public Instant getFinishedAt() { return finishedAt; }

    public boolean isFinished() {
        return status == JobStatus.DONE || status == JobStatus.ERROR;
    }

    // Atualizacoes de progresso podem chegar atrasadas (thread leitora do yt-dlp);
    // depois de DONE/ERROR elas sao ignoradas para o job nao "voltar" a andamento.
    synchronized void setStatus(JobStatus status) {
        if (!isFinished()) {
            this.status = status;
        }
    }

    synchronized void setProgress(double progress) {
        if (!isFinished()) {
            this.progress = progress;
        }
    }

    synchronized void complete(Path file) {
        this.file = file;
        this.progress = 100;
        this.finishedAt = Instant.now();
        this.status = JobStatus.DONE;
    }

    synchronized void fail(String error) {
        this.error = error;
        this.finishedAt = Instant.now();
        this.status = JobStatus.ERROR;
    }
}
