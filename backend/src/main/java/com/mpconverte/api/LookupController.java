package com.mpconverte.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.mpconverte.api.dto.InfoRequest;
import com.mpconverte.api.dto.LookupResponse;
import com.mpconverte.lookup.VideoLookupService;
import com.mpconverte.ytdlp.UrlValidator;

import jakarta.validation.Valid;

/** Busca das informações de um vídeo, com progresso: inicia e depois consulta o andamento. */
@RestController
@RequestMapping("/api/videos/lookups")
public class LookupController {

    private final UrlValidator urlValidator;
    private final VideoLookupService lookups;

    public LookupController(UrlValidator urlValidator, VideoLookupService lookups) {
        this.urlValidator = urlValidator;
        this.lookups = lookups;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public LookupResponse startLookup(@Valid @RequestBody InfoRequest request) {
        return LookupResponse.from(lookups.start(urlValidator.validate(request.url())));
    }

    @GetMapping("/{id}")
    public LookupResponse getLookup(@PathVariable String id) {
        return LookupResponse.from(lookups.get(id));
    }
}
