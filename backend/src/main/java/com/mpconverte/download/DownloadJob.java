package com.mpconverte.download;

import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

import com.mpconverte.media.MediaRequest;

/**
 * Estado de um download. Atualizado pela thread do worker e lido pela API.
 * Depois de DONE ou ERROR o estado não muda mais: atualizações de progresso
 * atrasadas (vindas da thread leitora do yt-dlp) são ignoradas.
 */
public class DownloadJob {

    private final String id = UUID.randomUUID().toString();
    private final MediaRequest request;

    private volatile JobStatus status = JobStatus.QUEUED;
    private volatile double progress;
    private volatile Path file;
    private volatile String error;
    private volatile Instant finishedAt;

    public DownloadJob(MediaRequest request) {
        this.request = request;
    }

    public String getId() { return id; }
    public MediaRequest getRequest() { return request; }
    public JobStatus getStatus() { return status; }
    public double getProgress() { return progress; }
    public Path getFile() { return file; }
    public String getError() { return error; }

    public boolean isFinished() {
        return status == JobStatus.DONE || status == JobStatus.ERROR;
    }

    public boolean isFinishedBefore(Instant instant) {
        Instant finished = finishedAt;
        return finished != null && finished.isBefore(instant);
    }

    synchronized void markDownloading() {
        if (!isFinished()) {
            status = JobStatus.DOWNLOADING;
        }
    }

    /**
     * Em 100% o yt-dlp ainda junta áudio e vídeo ou converte para MP3. Quando há um
     * segundo stream (áudio separado), o percentual volta a 0 e o download continua.
     */
    synchronized void reportProgress(double percent) {
        if (isFinished()) {
            return;
        }
        progress = percent;
        status = percent >= 100 ? JobStatus.PROCESSING : JobStatus.DOWNLOADING;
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
