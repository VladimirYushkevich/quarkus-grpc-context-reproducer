package org.acme.reproducer;

import io.grpc.Context;
import io.smallrye.common.vertx.VertxContext;
import io.vertx.core.Vertx;

public class StorageCallResults {
  private static final String GRPC_CONTEXT = "GRPC_CONTEXT";

  private StorageCallResults() {}

  public static ContextState currentContextState() {
    Context current = Context.current();
    io.vertx.core.Context vertxContext = Vertx.currentContext();
    Context vertxGrpcContext = vertxContext == null ? null : vertxContext.getLocal(GRPC_CONTEXT);
    return new ContextState(
        VertxContext.isOnDuplicatedContext(),
        identity(vertxContext),
        identity(current),
        current == Context.ROOT,
        current.isCancelled(),
        identity(vertxGrpcContext),
        vertxGrpcContext == current,
        vertxGrpcContext != null && vertxGrpcContext.isCancelled());
  }

  public record StorageCallResult(
      String callName,
      boolean succeeded,
      ContextState beforeStorageCall,
      ContextState afterStorageCall,
      String status,
      String message) {}

  public record ContextState(
      boolean duplicatedContext,
      String vertxContextId,
      String currentContextId,
      boolean currentWasRoot,
      boolean currentCancelled,
      String vertxGrpcContextId,
      boolean vertxGrpcContextSameAsCurrent,
      boolean vertxGrpcContextCancelled) {}

  private static String identity(Object value) {
    return value == null ? "null" : Integer.toHexString(System.identityHashCode(value));
  }
}
