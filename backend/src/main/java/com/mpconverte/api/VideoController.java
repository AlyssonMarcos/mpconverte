package com.mpconverte.api;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.mpconverte.api.dto.Dtos.DownloadRequest;
import com.mpconverte.api.dto.Dtos.InfoRequest;
import com.mpconverte.api.dto.Dtos.JobResponse;
import com.mpconverte.common.ApiException;
import com.mpconverte.download.DownloadJob;
import com.mpconverte.download.DownloadService;
import com.mpconverte.download.JobStatus;
import com.mpconverte.ytdlp.UrlValidator;
import com.mpconverte.ytdlp.VideoInfo;
import com.mpconverte.ytdlp.YtDlpService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class VideoController {

    private final UrlValidator urlValidator;
    private final YtDlpService ytDlp;
    private final DownloadService downloads;

    public VideoController(UrlValidator urlValidator, YtDlpService ytDlp, DownloadService downloads) {
        this.urlValidator = urlValidator;
        this.ytDlp = ytDlp;
        this.downloads = downloads;
    }

    @PostMapping("/videos/info")
    public VideoInfo info(@Valid @RequestBody InfoRequest req) {
        return ytDlp.fetchInfo(urlValidator.validate(req.url()));
    }

    @PostMapping("/downloads")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobResponse startDownload(@Valid @RequestBody DownloadRequest req) {
        String url = urlValidator.validate(req.url());
        return JobResponse.from(downloads.start(url, req.format(), req.quality()));
    }

    @GetMapping("/downloads/{id}")
    public JobResponse status(@PathVariable String id) {
        return JobResponse.from(downloads.get(id));
    }

    @GetMapping("/downloads/{id}/file")
    public ResponseEntity<Resource> file(@PathVariable String id) {
        DownloadJob job = downloads.get(id);
        if (job.getStatus() != JobStatus.DONE || job.getFile() == null) {
            throw new ApiException(HttpStatus.CONFLICT, "O arquivo ainda nao esta pronto");
        }
        Path file = job.getFile();
        FileSystemResource resource = new FileSystemResource(file);
        if (!resource.exists()) {
            throw new ApiException(HttpStatus.GONE, "O arquivo expirou");
        }
        String name = file.getFileName().toString();
        MediaType type = MediaTypeFactory.getMediaType(name).orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
                .body(resource);
    }
}
