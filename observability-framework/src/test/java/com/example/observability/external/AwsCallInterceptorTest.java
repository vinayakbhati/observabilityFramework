package com.example.observability.external;

import com.example.observability.core.TraceStep;
import com.example.observability.core.WorkflowContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.interceptor.ExecutionAttributes;
import software.amazon.awssdk.core.interceptor.SdkExecutionAttribute;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AwsCallInterceptorTest {

    private final AwsCallInterceptor interceptor = new AwsCallInterceptor();

    @AfterEach
    void clear() {
        WorkflowContext.clear();
    }

    @Test
    void recordsDynamoDbAndLambdaCalls() {
        WorkflowContext context = WorkflowContext.begin("trace-0001", "/orders", "GET");

        call("DynamoDb", "GetItem");
        call("Lambda", "Invoke");

        List<TraceStep> steps = context.summarize(200, false).tracePath();
        assertEquals("DYNAMODB", steps.get(0).interaction());
        assertEquals("GetItem", steps.get(0).target());
        assertEquals("LAMBDA", steps.get(1).interaction());
        assertEquals("Invoke", steps.get(1).target());
    }

    @Test
    void doesNothingOutsideARequest() {
        call("DynamoDb", "GetItem");
    }

    private void call(String service, String operation) {
        ExecutionAttributes attributes = new ExecutionAttributes();
        attributes.putAttribute(SdkExecutionAttribute.SERVICE_NAME, service);
        attributes.putAttribute(SdkExecutionAttribute.OPERATION_NAME, operation);
        interceptor.beforeExecution(null, attributes);
        interceptor.afterExecution(null, attributes);
    }
}
