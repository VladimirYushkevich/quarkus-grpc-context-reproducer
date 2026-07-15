package org.acme.reproducer;

import java.time.Duration;

import org.acme.reproducer.StorageCallResults.ContextState;
import org.acme.reproducer.StorageCallResults.StorageCallResult;
import org.acme.reproducer.grpc.CatalogServiceGrpc;
import org.acme.reproducer.grpc.CreateTableRequest;

import io.grpc.Channel;
import io.quarkus.grpc.GrpcClient;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/reproducer")
public class ReproducerResource {
  @GrpcClient("catalog")
  Channel catalogChannel;

  @Inject StorageCallResults results;

  @GET
  @Path("/after-return")
  @Produces(MediaType.TEXT_PLAIN)
  public Response normalCatalogCallThenObserveAsyncStorageCall(@QueryParam("fork") boolean fork)
      throws Exception {
    results.reset();

    CatalogServiceGrpc.newBlockingStub(catalogChannel)
        .createTable(CreateTableRequest.newBuilder().setForkStorageCall(fork).build());

    ContextState catalogCallContext = results.awaitStarted(Duration.ofSeconds(5));
    StorageCallResult storageCall = results.awaitCompleted(Duration.ofSeconds(5));

    int status = storageCall.succeeded() ? 200 : 500;
    return Response.status(status)
        .entity(formatResult(fork, catalogCallContext, storageCall))
        .build();
  }

  private static String formatResult(
      boolean fork, ContextState catalogCallContext, StorageCallResult storageCall) {
    return """
        forkStorageCall=%s
        catalogCallDuplicatedContext=%s
        catalogCallWasRoot=%s
        catalogCallCancelledAtStart=%s
        beforeStorageCallDuplicatedContext=%s
        beforeStorageCallWasRoot=%s
        beforeStorageCallCancelled=%s
        storageCallSucceeded=%s
        storageCallStatus=%s
        storageCallMessage=%s
        """
        .formatted(
            fork,
            catalogCallContext.duplicatedContext(),
            catalogCallContext.wasRoot(),
            catalogCallContext.cancelled(),
            storageCall.beforeStorageCall().duplicatedContext(),
            storageCall.beforeStorageCall().wasRoot(),
            storageCall.beforeStorageCall().cancelled(),
            storageCall.succeeded(),
            storageCall.status(),
            storageCall.message());
  }
}
