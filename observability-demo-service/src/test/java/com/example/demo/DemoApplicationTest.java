package com.example.demo;

import com.example.observability.core.RequestSummary;
import com.example.observability.core.StepType;
import com.example.observability.core.SummaryPublisher;
import com.example.observability.core.TraceStep;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.http.ResponseEntity;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DemoApplicationTest {

    private static final BlockingQueue<RequestSummary> SUMMARIES = new LinkedBlockingQueue<>();

    @Autowired
    private TestRestTemplate http;

    @Test
    void tracesOneRequestAcrossTwoServices() throws InterruptedException {
        ResponseEntity<String> response = http.getForEntity("/api/products/42", String.class);
        assertEquals("Product 42: 7 in stock", response.getBody());

        // The two summaries can arrive in either order.
        RequestSummary first = SUMMARIES.poll(5, TimeUnit.SECONDS);
        RequestSummary second = SUMMARIES.poll(5, TimeUnit.SECONDS);
        assertNotNull(first);
        assertNotNull(second);
        RequestSummary product = first.api().path().equals("/api/products/42") ? first : second;

        assertEquals(first.traceId(), second.traceId());
        assertEquals(product.traceId(), response.getHeaders().getFirst("X-Trace-Id"));
        assertEquals("SUCCESS", product.status());
        assertEquals(4, product.tracePath().size());
        assertEquals("DemoController", product.tracePath().get(0).className());
        assertEquals("ProductService", product.tracePath().get(1).className());
        assertEquals("StockClient", product.tracePath().get(2).className());

        TraceStep rest = product.tracePath().get(3);
        assertEquals(StepType.EXTERNAL, rest.type());
        assertEquals("REST", rest.interaction());
        assertTrue(rest.durationMs() >= 150);
    }

    @TestConfiguration
    static class Config {
        @Bean
        SummaryPublisher collectingPublisher() {
            return SUMMARIES::add;
        }
    }
}
