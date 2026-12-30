package com.example.observability.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Default publisher: writes the JSON summary to the log. */
public final class LogSummaryPublisher implements SummaryPublisher {

    private static final Logger log = LoggerFactory.getLogger("observability.summary");

    private final InfoSummarizer summarizer;

    public LogSummaryPublisher(InfoSummarizer summarizer) {
        this.summarizer = summarizer;
    }

    @Override
    public void publish(RequestSummary summary) {
        if (log.isInfoEnabled()) {
            log.info("{}", summarizer.toJson(summary));
        }
    }
}
