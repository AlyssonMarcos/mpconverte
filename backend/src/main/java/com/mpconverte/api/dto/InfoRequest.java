package com.mpconverte.api.dto;

import jakarta.validation.constraints.NotBlank;

public record InfoRequest(@NotBlank String url) {
}
