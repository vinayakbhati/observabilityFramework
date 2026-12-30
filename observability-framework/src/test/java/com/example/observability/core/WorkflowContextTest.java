package com.example.observability.core;

import com.example.observability.external.RestCall;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorkflowContextTest {

    private final AtomicLong nanos = new AtomicLong();
    private final WorkflowContext context =
            new WorkflowContext("trace-0001", "/v1/getData", "GET", nanos::get);

    private void advanceMs(long ms) {
        nanos.addAndGet(ms * 1_000_000);
    }

    @Test
    void writesTheWholeRequestAsOneJsonLine() {
        ActiveStep controller = context.startInternal("Controller", "getData");
        advanceMs(10);
        ActiveStep client = context.startInternal("OtherServiceClient", "getData");
        ActiveStep rest = context.startExternal(
                new RestCall("GET", URI.create("https://other.example/items?token=secret")));
        advanceMs(540);
        rest.succeed();
        client.succeed();
        advanceMs(5);
        controller.succeed();

        assertEquals("{\"traceId\":\"trace-0001\","
                        + "\"api\":{\"path\":\"/v1/getData\",\"methodType\":\"GET\"},"
                        + "\"totalDurationMs\":555,"
                        + "\"tracePath\":["
                        + "{\"class\":\"Controller\",\"method\":\"getData\",\"type\":\"INTERNAL\",\"durationMs\":555},"
                        + "{\"class\":\"OtherServiceClient\",\"method\":\"getData\",\"type\":\"INTERNAL\",\"durationMs\":540},"
                        + "{\"class\":\"OtherServiceClient\",\"method\":\"getData\",\"type\":\"EXTERNAL\","
                        + "\"interaction\":\"REST\",\"target\":\"GET other.example/items\",\"durationMs\":540}"
                        + "],\"httpStatus\":200,\"status\":\"SUCCESS\"}",
                new InfoSummarizer().toJson(context.summarize(200, false)));
    }

    @Test
    void externalCallBelongsToTheMethodThatIsStillRunning() {
        context.startInternal("Outer", "run");
        context.startInternal("Inner", "run").succeed();
        context.startExternal(new RestCall("GET", URI.create("http://x.example")));

        assertEquals("Outer", context.summarize(200, false).tracePath().get(2).className());
    }

    @Test
    void recordsTheErrorTypeButNotItsMessage() {
        context.startInternal("Service", "save").fail(new IllegalStateException("private detail"));

        String json = new InfoSummarizer().toJson(context.summarize(200, true));

        assertFalse(json.contains("private detail"));
        assertEquals("IllegalStateException", context.summarize(200, true).tracePath().get(0).error());
        assertEquals("SERVER_ERROR", context.summarize(200, true).status());
        assertNull(context.summarize(200, true).httpStatus());
    }

    @Test
    void mapsHttpStatusToOutcome() {
        assertEquals("SUCCESS", context.summarize(302, false).status());
        assertEquals("CLIENT_ERROR", context.summarize(404, false).status());
        assertEquals("SERVER_ERROR", context.summarize(503, false).status());
    }

    @Test
    void limitsTheNumberOfStoredSteps() {
        for (int i = 0; i < WorkflowContext.MAX_STEPS + 3; i++) {
            context.startInternal("Loop", "run").succeed();
        }
        RequestSummary summary = context.summarize(200, false);

        assertEquals(WorkflowContext.MAX_STEPS, summary.tracePath().size());
        assertEquals(3, summary.droppedSteps().intValue());
    }

    @Test
    void rejectsUnsafeIncomingTraceIds() {
        assertEquals("abc-12345", TraceIds.acceptOrCreate("abc-12345"));
        assertNotEquals("bad\nid-12345", TraceIds.acceptOrCreate("bad\nid-12345"));
        assertEquals(36, TraceIds.acceptOrCreate(null).length());
    }
}
