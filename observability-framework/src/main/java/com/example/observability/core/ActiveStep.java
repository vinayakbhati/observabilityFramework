package com.example.observability.core;

/** A step that has started. Closing it records its duration; closing it twice has no effect. */
public final class ActiveStep {

    private final WorkflowContext context;
    private final String className;
    private final String method;
    private final StepType type;
    private final String interaction;
    private final String target;
    private final long startNanos;

    private boolean finished;
    private long durationMs;
    private String error;

    ActiveStep(WorkflowContext context, String className, String method, StepType type,
               String interaction, String target, long startNanos) {
        this.context = context;
        this.className = className;
        this.method = method;
        this.type = type;
        this.interaction = interaction;
        this.target = target;
        this.startNanos = startNanos;
    }

    public void succeed() {
        context.finish(this, null);
    }

    /** Records only the error class name, because messages can contain private data. */
    public void fail(Throwable cause) {
        context.finish(this, cause.getClass().getSimpleName());
    }

    void complete(long endNanos, String errorName) {
        if (!finished) {
            finished = true;
            durationMs = (endNanos - startNanos) / 1_000_000;
            error = errorName;
        }
    }

    TraceStep toStep(long nowNanos) {
        long duration = finished ? durationMs : (nowNanos - startNanos) / 1_000_000;
        return new TraceStep(className, method, type, interaction, target, duration, error);
    }

    String className() {
        return className;
    }

    String method() {
        return method;
    }
}
