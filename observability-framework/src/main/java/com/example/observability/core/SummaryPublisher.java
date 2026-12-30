package com.example.observability.core;

/**
 * Observer that receives each finished summary.
 * Add a Spring bean of this type to send summaries to a metrics or tracing system.
 */
@FunctionalInterface
public interface SummaryPublisher {

    void publish(RequestSummary summary);
}
