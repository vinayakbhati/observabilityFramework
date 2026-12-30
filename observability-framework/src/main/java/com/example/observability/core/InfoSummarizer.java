package com.example.observability.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Turns a summary into one line of JSON. */
public final class InfoSummarizer {

    private final ObjectMapper mapper = new ObjectMapper();

    public String toJson(RequestSummary summary) {
        try {
            return mapper.writeValueAsString(summary);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not write the request summary", e);
        }
    }
}
