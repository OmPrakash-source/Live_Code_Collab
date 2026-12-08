package com.codeeditor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompileRequest(
        @NotBlank(message = "Code is required")
        @Size(max = 200_000, message = "Code exceeds maximum allowed length")
        String code,

        @NotBlank(message = "Language is required")
        String language,

        @Size(max = 50_000, message = "stdin exceeds maximum allowed length")
        String stdin
) {}
