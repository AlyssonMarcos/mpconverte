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

    void setStatus(JobStatus status) { this.status = status; }
    void setProgress(double progress) { this.progress = progress; }

    void complete(Path file) {
        this.file = file;
        this.progress = 100;
        this.status = JobStatus.DONE;
    }

    void fail(String error) {
        this.error = error;
        this.status = JobStatus.ERROR;
    }
}
