package com.example.observability.core;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/** One finished step of a request. This is what appears in the JSON summary. */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"class", "method", "type", "interaction", "target", "durationMs", "error"})
public record TraceStep(
        @JsonProperty("class") String className,
        String method,
        StepType type,
        String interaction,
        String target,
        long durationMs,
        String error) {
}
