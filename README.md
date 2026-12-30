# Observability Framework

[![build](https://github.com/vinayakbhati/observabilityFramework/actions/workflows/build.yml/badge.svg)](https://github.com/vinayakbhati/observabilityFramework/actions/workflows/build.yml)

A small Spring Boot library that writes **one JSON line per request**: which methods ran, which external calls were made, and how long each step took.

Add the dependency and it works. Your application code does not change.

```json
{
  "traceId": "b3c7d2a1-ff32-4f2d-b9fa-8c9a9b1edc01",
  "api": { "path": "/api/products/42", "methodType": "GET" },
  "totalDurationMs": 231,
  "tracePath": [
    { "class": "DemoController", "method": "product",  "type": "INTERNAL", "durationMs": 226 },
    { "class": "ProductService", "method": "describe", "type": "INTERNAL", "durationMs": 224 },
    { "class": "StockClient",    "method": "getStock", "type": "INTERNAL", "durationMs": 223 },
    { "class": "StockClient",    "method": "getStock", "type": "EXTERNAL", "interaction": "REST",
      "target": "GET localhost:8080/api/stock/42", "durationMs": 215 }
  ],
  "httpStatus": 200,
  "status": "SUCCESS"
}
```

The times above are an example. The real output is a single line.

## Run the demo

You need Java 17+ and Maven.

```
mvn install
java -jar observability-demo-service/target/observability-demo-service-2.0.0.jar
curl -i http://localhost:8080/api/products/42
```

The demo calls itself over HTTP to act as a second service. The log shows two summaries with the same trace ID.

## What it tracks

| Step | How |
|---|---|
| Controllers, services, repositories, components | Spring AOP, for classes in your application's package |
| REST calls | Interceptor for `RestClient` and `RestTemplate` |
| DynamoDB, Lambda and other AWS calls | Interceptor for AWS SDK v2, found automatically by the SDK |

The trace ID comes from the `X-Trace-Id` header, or a new one is created. It is added to the response, to outgoing REST calls, and to the logging context (MDC) as `traceId`.

## Design

```mermaid
flowchart LR
    A[Request] --> B[ObservabilityFilter]
    B --> C[AutoTraceAspect]
    C --> D[REST / AWS interceptors]
    B & C & D --> E[WorkflowContext]
    E --> F[RequestSummary]
    F --> G[SummaryPublisher]
```

| Pattern | Where | Why |
|---|---|---|
| AOP | `AutoTraceAspect` | Times methods without changing them |
| Strategy | `ExternalCall`: `RestCall`, `AwsCall` | A new call type is a new class; the core stays the same |
| Builder | `RequestSummary.Builder` | Builds the summary step by step |
| Observer | `SummaryPublisher` | Several systems can receive each summary |

To send summaries somewhere else, add a bean:

```java
@Bean
SummaryPublisher slowRequestAlert() {
    return summary -> {
        if (summary.totalDurationMs() > 1000) {
            // send a metric or an alert
        }
    };
}
```

On AWS, send the application log to CloudWatch and query the JSON with Logs Insights.

## Settings

| Property | Default | Meaning |
|---|---|---|
| `observability.enabled` | `true` | Turns the library on or off |
| `observability.base-package` | Package of the main class | Which classes to trace |
| `observability.exclude-paths` | `/actuator` | Paths, by prefix, that are not traced |

## Privacy and safety

- Query strings, request bodies and error messages are never recorded.
- URL paths are recorded, so avoid private data in paths.
- Incoming trace IDs are checked, to prevent log injection.
- An error in a publisher does not affect the request.
- A request stores at most 500 steps.

## Limits

- Work started on another thread (`@Async`, WebFlux) is not linked to the request.
- Spring traces only calls that go through a bean, so a method calling another method in the same class is not shown.
- `RestTemplate` and `RestClient` must be created from Spring's builders.
- AWS tracking is covered by unit tests, not by a test against real AWS.
- There is no built-in OpenTelemetry or Prometheus export. `SummaryPublisher` is the place to add one.
