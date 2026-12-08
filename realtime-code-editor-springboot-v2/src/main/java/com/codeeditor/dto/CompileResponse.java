package com.codeeditor.dto;

public record CompileResponse(
        String stdout,
        String stderr,
        String time,
        Integer memory,
        String status
) {}
