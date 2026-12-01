package com.mpconverte.api.dto;

import com.mpconverte.download.DownloadJob;
import com.mpconverte.download.JobStatus;
import com.mpconverte.download.MediaFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class Dtos {

    private Dtos() {
    }

    public record InfoRequest(@NotBlank String url) {
    }

    public record DownloadRequest(
            @NotBlank String url,
            @NotNull MediaFormat format,
            /** Altura maxima do video (ex.: 720). Nulo = melhor qualidade. Ignorado para MP3. */
            Integer quality) {
    }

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
                    job.getFormat(),
                    job.getFile() == null ? null : job.getFile().getFileName().toString(),
                    job.getError());
        }
    }
}
