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

import com.mpconverte.api.dto.DownloadRequest;
import com.mpconverte.api.dto.InfoRequest;
import com.mpconverte.api.dto.JobResponse;
import com.mpconverte.download.DownloadService;
import com.mpconverte.media.MediaRequest;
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
    public VideoInfo getVideoInfo(@Valid @RequestBody InfoRequest request) {
        return ytDlp.fetchInfo(urlValidator.validate(request.url()));
    }

    @PostMapping("/downloads")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobResponse startDownload(@Valid @RequestBody DownloadRequest request) {
        MediaRequest media = new MediaRequest(
                urlValidator.validate(request.url()), request.format(), request.quality());
        return JobResponse.from(downloads.start(media));
    }

    @GetMapping("/downloads/{id}")
    public JobResponse getDownloadStatus(@PathVariable String id) {
        return JobResponse.from(downloads.get(id));
    }

    @GetMapping("/downloads/{id}/file")
    public ResponseEntity<Resource> getDownloadFile(@PathVariable String id) {
        return asAttachment(downloads.getReadyFile(id));
    }

    private static ResponseEntity<Resource> asAttachment(Path file) {
        String name = file.getFileName().toString();
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(name, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(name).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(new FileSystemResource(file));
    }
}
