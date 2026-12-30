package com.example.observability.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.function.LongSupplier;

/** Trace data for one request. It is bound to the request thread and safe to finish from another thread. */
public final class WorkflowContext {

    /** Protects memory if a request makes a very large number of calls. */
    static final int MAX_STEPS = 500;

    private static final ThreadLocal<WorkflowContext> CURRENT = new ThreadLocal<>();

    private final String traceId;
    private final String path;
    private final String httpMethod;
    private final LongSupplier nanoClock;
    private final long startNanos;
    private final List<ActiveStep> steps = new ArrayList<>();
    private final Deque<ActiveStep> internalStack = new ArrayDeque<>();
    private int droppedSteps;

    WorkflowContext(String traceId, String path, String httpMethod, LongSupplier nanoClock) {
        this.traceId = traceId;
        this.path = path;
        this.httpMethod = httpMethod;
        this.nanoClock = nanoClock;
        this.startNanos = nanoClock.getAsLong();
    }

    public static WorkflowContext begin(String traceId, String path, String httpMethod) {
        WorkflowContext context = new WorkflowContext(traceId, path, httpMethod, System::nanoTime);
        CURRENT.set(context);
        return context;
    }

    public static Optional<WorkflowContext> current() {
        return Optional.ofNullable(CURRENT.get());
    }

    public static void clear() {
        CURRENT.remove();
    }

    public String traceId() {
        return traceId;
    }

    public synchronized ActiveStep startInternal(String className, String method) {
        ActiveStep step = new ActiveStep(this, className, method, StepType.INTERNAL, null, null,
                nanoClock.getAsLong());
        add(step);
        internalStack.push(step);
        return step;
    }

    /** The step is attributed to the traced method that is making the call. */
    public synchronized ActiveStep startExternal(ExternalCall call) {
        ActiveStep caller = internalStack.peek();
        ActiveStep step = new ActiveStep(this,
                caller == null ? null : caller.className(),
                caller == null ? null : caller.method(),
                StepType.EXTERNAL, call.interaction(), call.target(), nanoClock.getAsLong());
        add(step);
        return step;
    }

    synchronized void finish(ActiveStep step, String errorName) {
        step.complete(nanoClock.getAsLong(), errorName);
        internalStack.remove(step);
    }

    /** Builds the summary. Steps are listed in the order in which they started. */
    public synchronized RequestSummary summarize(int httpStatus, boolean failed) {
        long now = nanoClock.getAsLong();
        RequestSummary.Builder builder = RequestSummary.builder()
                .traceId(traceId)
                .api(path, httpMethod)
                .totalDurationMs((now - startNanos) / 1_000_000)
                .outcome(httpStatus, failed)
                .droppedSteps(droppedSteps);
        steps.forEach(step -> builder.step(step.toStep(now)));
        return builder.build();
    }

    private void add(ActiveStep step) {
        if (steps.size() < MAX_STEPS) {
            steps.add(step);
        } else {
            droppedSteps++;
        }
    }
}
