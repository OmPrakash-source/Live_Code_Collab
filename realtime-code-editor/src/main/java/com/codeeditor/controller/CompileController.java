package com.codeeditor.controller;

import com.codeeditor.dto.CompileRequest;
import com.codeeditor.dto.CompileResponse;
import com.codeeditor.service.Judge0Service;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// POST /compile - frontend se aaya code run karke output return karta hai
@RestController
@RequestMapping("/compile")
public class CompileController {

    private final Judge0Service judge0Service;

    public CompileController(Judge0Service judge0Service) {
        this.judge0Service = judge0Service;
    }

    @PostMapping
    public ResponseEntity<CompileResponse> compile(@Valid @RequestBody CompileRequest request) {
        CompileResponse result = judge0Service.runCode(request);
        return ResponseEntity.ok(result);
    }
}
