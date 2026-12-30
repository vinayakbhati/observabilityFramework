package com.example.observability.core;

/**
 * Strategy for describing one kind of external call.
 * To support a new kind (SQS, a database, ...), add an implementation; the core does not change.
 */
public interface ExternalCall {

    /** Short name such as REST, DYNAMODB or LAMBDA. */
    String interaction();

    /** What was called. Must not contain query strings, credentials or payloads. */
    String target();
}
