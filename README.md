# Quarkus gRPC Context Reproducer

This is a small Quarkus Maven project that reproduces an outbound gRPC call
failing because it inherits the current gRPC `Context` from a just-completed
server-side gRPC response on a Vert.x duplicated context.

It uses Quarkus `3.37.3`.

## What It Shows

The app contains:

- A REST endpoint: `/reproducer/after-return`
- A gRPC `CatalogService`, simulating an API service such as a catalog server
- A gRPC `StorageManagerService`, simulating a downstream dependency

The `/reproducer/after-return` endpoint:

1. Starts a real gRPC client call to `CatalogService/CreateTable`.
2. The catalog gRPC handler starts on a Vert.x duplicated context.
3. The catalog gRPC handler sends `onNext(...)` and `onCompleted()` to complete
   the `CreateTable` response.
4. The same handler then calls the simulated `StorageManagerService` using a
   real outbound gRPC client.

On the affected behavior, after the catalog gRPC response is completed,
`Context.current()` on the same duplicated Vert.x context is no longer
`Context.ROOT`. The storage-manager client call inherits that gRPC context and
fails with:

```text
CANCELLED: io.grpc.Context was cancelled without error
```

The fork variant calls `/reproducer/after-return?fork=true`. It performs the same
catalog gRPC call and storage-manager call, but wraps the downstream call in
`Context.current().fork().run(...)`. That downstream call succeeds because it no
longer inherits cancellation from the current gRPC context.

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
curl -i http://localhost:8080/reproducer/after-return
curl -i 'http://localhost:8080/reproducer/after-return?fork=true'
```

The first request returns HTTP 500 and logs the downstream gRPC stacktrace in the
`quarkus:dev` terminal. The fork variant returns HTTP 200.
