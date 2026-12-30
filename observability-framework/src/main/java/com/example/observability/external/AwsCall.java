package com.example.observability.external;

import com.example.observability.core.ExternalCall;

import java.util.Locale;

/** Describes an AWS SDK call, for example DYNAMODB / GetItem or LAMBDA / Invoke. */
public record AwsCall(String service, String operation) implements ExternalCall {

    @Override
    public String interaction() {
        return service == null ? "AWS" : service.replace(" ", "").toUpperCase(Locale.ROOT);
    }

    @Override
    public String target() {
        return operation;
    }
}
