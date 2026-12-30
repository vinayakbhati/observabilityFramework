package com.example.observability.core;

import java.util.UUID;
import java.util.regex.Pattern;

public final class TraceIds {

    public static final String HEADER = "X-Trace-Id";
    public static final String MDC_KEY = "traceId";

    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9-]{8,64}");

    private TraceIds() {
    }

    /** Reuses the caller's ID so services share one trace. Unsafe values are replaced to prevent log injection. */
    public static String acceptOrCreate(String incoming) {
        return incoming != null && VALID.matcher(incoming).matches()
                ? incoming
                : UUID.randomUUID().toString();
    }
}
