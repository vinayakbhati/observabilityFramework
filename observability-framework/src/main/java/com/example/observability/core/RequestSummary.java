package com.example.observability.core;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.ArrayList;
import java.util.List;

/** The full story of one request, written as a single JSON object. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RequestSummary(
        String traceId,
        Api api,
        long totalDurationMs,
        List<TraceStep> tracePath,
        Integer droppedSteps,
        Integer httpStatus,
        String status) {

    public record Api(String path, String methodType) {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final List<TraceStep> steps = new ArrayList<>();
        private String traceId;
        private Api api;
        private long totalDurationMs;
        private Integer droppedSteps;
        private Integer httpStatus;
        private String status;

        private Builder() {
        }

        public Builder traceId(String value) {
            this.traceId = value;
            return this;
        }

        public Builder api(String path, String methodType) {
            this.api = new Api(path, methodType);
            return this;
        }

        public Builder totalDurationMs(long value) {
            this.totalDurationMs = value;
            return this;
        }

        public Builder step(TraceStep step) {
            this.steps.add(step);
            return this;
        }

        public Builder droppedSteps(int count) {
            this.droppedSteps = count == 0 ? null : count;
            return this;
        }

        /** When the request threw, the final HTTP status is not known yet, so it is left out. */
        public Builder outcome(int code, boolean failed) {
            this.httpStatus = failed ? null : code;
            if (failed || code >= 500) {
                this.status = "SERVER_ERROR";
            } else if (code >= 400) {
                this.status = "CLIENT_ERROR";
            } else {
                this.status = "SUCCESS";
            }
            return this;
        }

        public RequestSummary build() {
            return new RequestSummary(traceId, api, totalDurationMs, List.copyOf(steps),
                    droppedSteps, httpStatus, status);
        }
    }
}
