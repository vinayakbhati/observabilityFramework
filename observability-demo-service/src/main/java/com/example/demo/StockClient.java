package com.example.demo;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls the stock endpoint over HTTP. The demo calls itself, so you only need to run one application. */
@Component
public class StockClient {

    private final RestClient http;
    private final Environment environment;

    public StockClient(RestClient.Builder builder, Environment environment) {
        this.http = builder.build();
        this.environment = environment;
    }

    public String getStock(String id) {
        String port = environment.getProperty("local.server.port");
        return http.get()
                .uri("http://localhost:" + port + "/api/stock/{id}", id)
                .retrieve()
                .body(String.class);
    }
}
