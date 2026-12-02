package com.mpconverte.api.dto;

import java.nio.file.Path;

import com.mpconverte.download.DownloadJob;
import com.mpconverte.download.JobStatus;
import com.mpconverte.media.MediaFormat;

public record JobResponse(
        String id,
        JobStatus status,
        double progress,
        MediaFormat format,
        String fileName,
        String error) {

    public static JobResponse from(DownloadJob job) {
        return new JobResponse(
                job.getId(),
                job.getStatus(),
                job.getProgress(),
                job.getRequest().format(),
                fileName(job.getFile()),
                job.getError());
    }

    private static String fileName(Path file) {
        return file == null ? null : file.getFileName().toString();
    }
}
