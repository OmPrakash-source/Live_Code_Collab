package com.codeeditor.dto;

// Compiler execution result: stdout, stderr, CPU time, total elapsed time, memory (KB), aur status
public record CompileResponse(
        String stdout,
        String stderr,
        String time,
        String totalTime,
        Integer memory,
        String status
) {}
