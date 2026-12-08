package com.codeeditor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

// Main entry point - yahan se pura Spring Boot server start hota hai
@SpringBootApplication
@EnableScheduling // Background auto-cleanup timer enable karne ke liye
public class CodeEditorApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodeEditorApplication.class, args);
    }
}
