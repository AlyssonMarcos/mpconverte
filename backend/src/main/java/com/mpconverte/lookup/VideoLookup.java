package com.mpconverte.lookup;

import java.time.Instant;
import java.util.UUID;

import com.mpconverte.ytdlp.VideoInfo;

/**
 * Uma busca de informações de vídeo em andamento. Depois de DONE ou ERROR o estado
 * não muda mais, e o progresso nunca volta para trás.
 */
public class VideoLookup {

    private final String id = UUID.randomUUID().toString();
    private final String url;

    private volatile LookupStatus status = LookupStatus.RUNNING;
    private volatile int progress;
    private volatile VideoInfo info;
    private volatile String error;
    private volatile Instant finishedAt;

    public VideoLookup(String url) {
        this.url = url;
    }

    public String getId() { return id; }
    public String getUrl() { return url; }
    public LookupStatus getStatus() { return status; }
    public int getProgress() { return progress; }
    public VideoInfo getInfo() { return info; }
    public String getError() { return error; }

    public boolean isFinished() {
        return status != LookupStatus.RUNNING;
    }

    public boolean isFinishedBefore(Instant instant) {
        Instant finished = finishedAt;
        return finished != null && finished.isBefore(instant);
    }

    synchronized void reportProgress(int percent) {
        if (!isFinished() && percent > progress) {
            progress = percent;
        }
    }

    synchronized void complete(VideoInfo info) {
        this.info = info;
        this.progress = 100;
        this.finishedAt = Instant.now();
        this.status = LookupStatus.DONE;
    }

    synchronized void fail(String error) {
        this.error = error;
        this.finishedAt = Instant.now();
        this.status = LookupStatus.ERROR;
    }
}
