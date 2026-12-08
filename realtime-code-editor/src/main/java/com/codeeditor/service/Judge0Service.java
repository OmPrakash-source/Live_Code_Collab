package com.codeeditor.service;

import com.codeeditor.dto.CompileRequest;
import com.codeeditor.dto.CompileResponse;
import com.codeeditor.util.LanguageTemplates;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Ye service user ka code Base64 me encode karke Judge0 API ko bhejti hai
 * aur output (stdout, stderr, CPU time, total time, memory usage) wapas laati hai.
 */
@Service
public class Judge0Service {

    private static final Logger log = LoggerFactory.getLogger(Judge0Service.class);

    // Judge0 ke official language IDs
    private static final Map<String, Integer> LANGUAGE_ID_MAP = Map.of(
            "c", 50,
            "cpp", 54,
            "java", 62,
            "python", 71,
            "javascript", 63,
            "php", 68
    );

    private final RestClient restClient;
    private final String judge0Url;
    private final String apiKey;
    private final String apiHost;

    public Judge0Service(
            RestClient judge0RestClient,
            @Value("${judge0.url}") String judge0Url,
            @Value("${judge0.api-key:}") String apiKey,
            @Value("${judge0.api-host}") String apiHost
    ) {
        this.restClient = judge0RestClient;
        this.judge0Url = judge0Url.replaceAll("/+$", "");
        this.apiKey = apiKey;
        this.apiHost = apiHost;
    }

    public CompileResponse runCode(CompileRequest request) {
        String lang = request.language().trim().toLowerCase();

        if (!LanguageTemplates.isSupported(lang)) {
            throw new IllegalArgumentException("Unsupported language: " + request.language());
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("JUDGE0_API_KEY is not configured on the server");
        }

        Integer languageId = LANGUAGE_ID_MAP.get(lang);

        // Request body prepare karo (Base64 encoded)
        Map<String, Object> payload = new HashMap<>();
        payload.put("source_code", encodeBase64(request.code()));
        payload.put("language_id", languageId);

        if (request.stdin() != null && !request.stdin().isEmpty()) {
            payload.put("stdin", encodeBase64(request.stdin()));
        }

        long startNanos = System.nanoTime();

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.post()
                    .uri(judge0Url + "/submissions?base64_encoded=true&wait=true&fields=*")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-RapidAPI-Key", apiKey)
                    .header("X-RapidAPI-Host", apiHost)
                    .body(payload)
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                throw new RuntimeException("Empty response received from Judge0");
            }

            double elapsedSeconds = (System.nanoTime() - startNanos) / 1_000_000_000.0;

            String stdout = decodeBase64((String) response.get("stdout"));
            String stderr = buildErrorOutput(response);

            // 1) Program CPU Time (Judge0 'time' field)
            String cpuTime = parseDecimalField(response.get("time"));

            // 2) Total Time: Judge0 'wall_time' agar available hai toh woh lo, warna total round-trip time
            String wallTime = parseDecimalField(response.get("wall_time"));
            String totalTime = (wallTime != null)
                    ? wallTime
                    : String.format(Locale.US, "%.2f", elapsedSeconds);

            // 3) Memory Usage (KB) - Judge0 kabhi Number aur kabhi String bhejta hai, dono handle kiye hain
            Integer memory = parseIntegerField(response.get("memory"));

            String statusDesc = "Completed";
            Object statusObj = response.get("status");
            if (statusObj instanceof Map<?, ?> statusMap) {
                Object desc = statusMap.get("description");
                if (desc != null) {
                    statusDesc = String.valueOf(desc);
                }
            }

            return new CompileResponse(stdout, stderr, cpuTime, totalTime, memory, statusDesc);

        } catch (RestClientResponseException ex) {
            log.error("Judge0 HTTP error {}: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new RuntimeException("Compiler service returned error (" + ex.getStatusCode().value() + ")");
        } catch (Exception ex) {
            log.error("Judge0 execution failed: {}", ex.getMessage());
            throw new RuntimeException("Failed to reach compiler service: " + ex.getMessage());
        }
    }

    private String parseDecimalField(Object raw) {
        if (raw == null) {
            return null;
        }
        String text = String.valueOf(raw).trim();
        if (text.isEmpty() || text.equalsIgnoreCase("null")) {
            return null;
        }
        return text;
    }

    private Integer parseIntegerField(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number num) {
            return num.intValue();
        }
        try {
            String text = String.valueOf(raw).trim();
            if (text.isEmpty() || text.equalsIgnoreCase("null")) {
                return null;
            }
            return (int) Math.round(Double.parseDouble(text));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Compile error, runtime error (stderr), aur message ko ek saath combine karta hai
    private String buildErrorOutput(Map<String, Object> response) {
        StringBuilder sb = new StringBuilder();
        appendLine(sb, decodeBase64((String) response.get("compile_output")));
        appendLine(sb, decodeBase64((String) response.get("stderr")));
        appendLine(sb, decodeBase64((String) response.get("message")));
        return sb.toString();
    }

    private void appendLine(StringBuilder sb, String text) {
        if (text != null && !text.isBlank()) {
            if (!sb.isEmpty()) {
                sb.append("\n");
            }
            sb.append(text);
        }
    }

    private String encodeBase64(String raw) {
        return Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    private String decodeBase64(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return "";
        }
        try {
            String cleaned = encoded.replaceAll("\\s+", "");
            byte[] decodedBytes = Base64.getDecoder().decode(cleaned);
            return new String(decodedBytes, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return encoded;
        }
    }
}
