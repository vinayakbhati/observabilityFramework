package com.example.observability.aop;

import com.example.observability.core.ActiveStep;
import com.example.observability.core.WorkflowContext;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;

/** Times each matched method. The methods to match are chosen in ObservabilityAutoConfiguration. */
public final class AutoTraceAspect implements MethodInterceptor {

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        WorkflowContext context = WorkflowContext.current().orElse(null);
        if (context == null) {
            return invocation.proceed();
        }
        ActiveStep step = context.startInternal(
                invocation.getMethod().getDeclaringClass().getSimpleName(),
                invocation.getMethod().getName());
        try {
            Object result = invocation.proceed();
            step.succeed();
            return result;
        } catch (Throwable t) {
            step.fail(t);
            throw t;
        }
    }
}
