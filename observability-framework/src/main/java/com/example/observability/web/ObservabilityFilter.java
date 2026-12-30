package com.example.observability.web;

import com.example.observability.core.RequestSummary;
import com.example.observability.core.SummaryPublisher;
import com.example.observability.core.TraceIds;
import com.example.observability.core.WorkflowContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** Opens a trace when a request arrives and publishes the summary when it ends. */
public class ObservabilityFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ObservabilityFilter.class);

    private final List<SummaryPublisher> publishers;
    private final List<String> excludePaths;

    public ObservabilityFilter(List<SummaryPublisher> publishers, List<String> excludePaths) {
        this.publishers = List.copyOf(publishers);
        this.excludePaths = List.copyOf(excludePaths);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return excludePaths.stream().anyMatch(request.getRequestURI()::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String traceId = TraceIds.acceptOrCreate(request.getHeader(TraceIds.HEADER));
        WorkflowContext context = WorkflowContext.begin(traceId, request.getRequestURI(), request.getMethod());
        MDC.put(TraceIds.MDC_KEY, traceId);
        response.setHeader(TraceIds.HEADER, traceId);
        boolean failed = true;
        try {
            chain.doFilter(request, response);
            failed = false;
        } finally {
            publish(context.summarize(response.getStatus(), failed));
            WorkflowContext.clear();
            MDC.remove(TraceIds.MDC_KEY);
        }
    }

    /** A broken publisher must never break the request. */
    private void publish(RequestSummary summary) {
        for (SummaryPublisher publisher : publishers) {
            try {
                publisher.publish(summary);
            } catch (RuntimeException e) {
                log.warn("Summary publisher {} failed", publisher.getClass().getName(), e);
            }
        }
    }
}
