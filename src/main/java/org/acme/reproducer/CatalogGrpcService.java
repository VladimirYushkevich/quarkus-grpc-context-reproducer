package org.acme.reproducer;

import org.acme.reproducer.StorageCallResults.ContextState;
import org.acme.reproducer.StorageCallResults.StorageCallResult;
import org.acme.reproducer.grpc.CatalogServiceGrpc;
import org.acme.reproducer.grpc.CreateTableReply;
import org.acme.reproducer.grpc.CreateTableRequest;
import org.acme.reproducer.grpc.GetStorageReply;
import org.jboss.logging.Logger;

import io.grpc.Context;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import io.smallrye.common.vertx.VertxContext;
import jakarta.inject.Inject;

@GrpcService
@Blocking
public class CatalogGrpcService extends CatalogServiceGrpc.CatalogServiceImplBase {
  private static final Logger LOGGER = Logger.getLogger(CatalogGrpcService.class);

  @Inject StorageCallResults results;
  @Inject StorageManagerServiceClient storageManagerServiceClient;

  @Override
  public void createTable(
      CreateTableRequest request, StreamObserver<CreateTableReply> responseObserver) {
    results.markStarted(currentContextState());
    responseObserver.onNext(CreateTableReply.newBuilder().setMessage("completed").build());
    // The downstream call intentionally starts after the inbound gRPC response is completed.
    responseObserver.onCompleted();
    callStorageManager(request.getForkStorageCall());
  }

  private void callStorageManager(boolean forkStorageCall) {
    // This is the context that the storage-manager blocking stub will inherit.
    ContextState beforeStorageCall = currentContextState();
    Runnable storageCall =
        () -> {
          try {
            GetStorageReply value = storageManagerServiceClient.getStorageConfig("table-location");
            results.record(
                new StorageCallResult(true, beforeStorageCall, "OK", value.getLocation()));
          } catch (RuntimeException exception) {
            Status status = Status.fromThrowable(exception);
            LOGGER.errorf(
                exception,
                "StorageManagerService/GetStorage failed. "
                    + "beforeStorageCallDuplicatedContext=%s, "
                    + "beforeStorageCallWasRoot=%s, "
                    + "beforeStorageCallCancelled=%s",
                beforeStorageCall.duplicatedContext(),
                beforeStorageCall.wasRoot(),
                beforeStorageCall.cancelled());
            results.record(
                new StorageCallResult(
                    false, beforeStorageCall, status.getCode().name(), exception.getMessage()));
          }
        };

    if (forkStorageCall) {
      // Control case: fork() prevents inheriting the completed server-call context.
      Context.current().fork().run(storageCall);
    } else {
      storageCall.run();
    }
  }

  private static ContextState currentContextState() {
    Context current = Context.current();
    return new ContextState(
        VertxContext.isOnDuplicatedContext(), current == Context.ROOT, current.isCancelled());
  }
}
