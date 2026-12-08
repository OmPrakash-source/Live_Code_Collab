package com.codeeditor.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

// Judge0 external API ko call karne ke liye RestClient bean (timeouts ke saath)
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient judge0RestClient(RestClient.Builder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10)); // 10 sec connection timeout
        factory.setReadTimeout(Duration.ofSeconds(30));    // 30 sec code execution wait timeout

        return builder
                .requestFactory(factory)
                .build();
    }
}
