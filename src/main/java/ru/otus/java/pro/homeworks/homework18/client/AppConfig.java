package ru.otus.java.pro.homeworks.homework18.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class AppConfig {
    @Bean
    public WebClient datastoreClient(WebClient.Builder builder, @Value("${datastore.url}") String url) {
        return builder.baseUrl(url).build();
    }
}