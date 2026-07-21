# Quarkus gRPC Context Reproducer

This is a small Quarkus Maven project that reproduces a normal outbound gRPC
blocking stub call failing because it inherits a stale cancelled gRPC
`Context` from Vert.x duplicated-context local storage.

It uses Quarkus `3.37.3`.

## What It Shows

The app contains:

- A REST endpoint: `/reproducer/load-table`
- A gRPC `StorageManagerService`, simulating a downstream dependency
- A `StorageManagerServiceClient`, using a generated blocking stub like a
  typical service-to-service client
- A fake implementation of SPIFFE's real `SpiffeWorkloadAPI` gRPC service
- A `SpiffeWorkloadApiClient`, using the actual
  `io.spiffe.workloadapi.DefaultWorkloadApiClient.fetchJwtSvid(...)` method

The `/reproducer/load-table` endpoint models a single REST request:

1. Call `StorageManagerService/GetStorage` normally. It succeeds.
2. Fetch a JWT-SVID through `DefaultWorkloadApiClient.fetchJwtSvid(...)`. This
   runs a blocking unary gRPC call under `Context.current().withCancellation()`,
   then closes the cancellable context, which is equivalent to `cancel(null)`.
3. Continue the same REST request and call `StorageManagerService/GetStorage`
   normally again.

The fake Workload API returns a syntactically valid JWT-SVID, but the client code
is the real SPIFFE Java client. Under normal gRPC context storage,
`cancellableContext.call(...)` detaches back to the previous context before
`close()` cancels the child context. With Quarkus gRPC context storage on a
Vert.x duplicated context, the restore to `Context.ROOT` can leave the child
context in `GRPC_CONTEXT`. When the try-with-resources block closes it, Vert.x
local storage points to a cancelled gRPC context with null cancellation cause.

After step 2, `Context.current()` is a cancelled non-root context and Vert.x
local storage has the same value under `GRPC_CONTEXT`:

```text
currentWasRoot=false
currentCancelled=true
vertxGrpcContextSameAsCurrent=true
vertxGrpcContextCancelled=true
```

The following normal blocking stub call inherits that stale cancelled context and
fails immediately:

```text
CANCELLED: io.grpc.Context was cancelled without error
```

The `/reproducer/load-table-with-fork` endpoint performs the same sequence, but
wraps each storage-manager call in `Context.current().fork()`. Those calls
succeed because they do not inherit cancellation from the stale current gRPC
context.

## Run

```bash
mvn test
```

Expected result:

```text
Tests run: 2, Failures: 0, Errors: 0
```

## Manual Run

```bash
mvn quarkus:dev
```

Then, in another terminal:

```bash
curl -i http://localhost:8080/reproducer/load-table
curl -i http://localhost:8080/reproducer/load-table-with-fork
```

The first request returns HTTP 500 and logs the downstream gRPC stack trace in
the `quarkus:dev` terminal. The fork variant returns HTTP 200.
