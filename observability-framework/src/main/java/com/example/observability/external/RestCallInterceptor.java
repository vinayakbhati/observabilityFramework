package com.example.observability.external;

import com.example.observability.core.ActiveStep;
import com.example.observability.core.TraceIds;
import com.example.observability.core.WorkflowContext;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/** Times RestTemplate and RestClient calls and passes the trace ID to the next service. */
public final class RestCallInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        WorkflowContext context = WorkflowContext.current().orElse(null);
        if (context == null) {
            return execution.execute(request, body);
        }
        request.getHeaders().set(TraceIds.HEADER, context.traceId());
        ActiveStep step = context.startExternal(new RestCall(request.getMethod().name(), request.getURI()));
        try {
            ClientHttpResponse response = execution.execute(request, body);
            step.succeed();
            return response;
        } catch (IOException | RuntimeException e) {
            step.fail(e);
            throw e;
        }
    }
}
