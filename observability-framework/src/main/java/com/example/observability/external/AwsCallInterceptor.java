package com.example.observability.external;

import com.example.observability.core.ActiveStep;
import com.example.observability.core.WorkflowContext;
import software.amazon.awssdk.core.interceptor.Context;
import software.amazon.awssdk.core.interceptor.ExecutionAttribute;
import software.amazon.awssdk.core.interceptor.ExecutionAttributes;
import software.amazon.awssdk.core.interceptor.ExecutionInterceptor;
import software.amazon.awssdk.core.interceptor.SdkExecutionAttribute;

/**
 * Times AWS SDK v2 calls such as DynamoDB and Lambda.
 * The SDK finds this class through the "execution.interceptors" file in this module's resources.
 */
public final class AwsCallInterceptor implements ExecutionInterceptor {

    private static final ExecutionAttribute<ActiveStep> STEP = new ExecutionAttribute<>("ObservabilityStep");

    @Override
    public void beforeExecution(Context.BeforeExecution context, ExecutionAttributes attributes) {
        WorkflowContext.current().ifPresent(workflow -> attributes.putAttribute(STEP,
                workflow.startExternal(new AwsCall(
                        attributes.getAttribute(SdkExecutionAttribute.SERVICE_NAME),
                        attributes.getAttribute(SdkExecutionAttribute.OPERATION_NAME)))));
    }

    @Override
    public void afterExecution(Context.AfterExecution context, ExecutionAttributes attributes) {
        ActiveStep step = attributes.getAttribute(STEP);
        if (step != null) {
            step.succeed();
        }
    }

    @Override
    public void onExecutionFailure(Context.FailedExecution context, ExecutionAttributes attributes) {
        ActiveStep step = attributes.getAttribute(STEP);
        if (step != null) {
            step.fail(context.exception());
        }
    }
}
