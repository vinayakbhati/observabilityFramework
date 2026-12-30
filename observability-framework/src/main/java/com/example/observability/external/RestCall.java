package com.example.observability.external;

import com.example.observability.core.ExternalCall;

import java.net.URI;

/** Describes an HTTP call. The query string is left out because it can hold private data. */
public record RestCall(String httpMethod, URI uri) implements ExternalCall {

    @Override
    public String interaction() {
        return "REST";
    }

    @Override
    public String target() {
        String port = uri.getPort() == -1 ? "" : ":" + uri.getPort();
        String path = uri.getRawPath() == null ? "" : uri.getRawPath();
        return httpMethod + " " + uri.getHost() + port + path;
    }
}
