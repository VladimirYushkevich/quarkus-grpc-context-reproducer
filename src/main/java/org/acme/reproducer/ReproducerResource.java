package org.acme.reproducer;

import static org.acme.reproducer.StorageCallResults.currentContextState;

import org.acme.reproducer.StorageCallResults.ContextState;
import org.acme.reproducer.StorageCallResults.StorageCallResult;
import org.acme.reproducer.grpc.GetStorageReply;
import org.jboss.logging.Logger;

import io.grpc.Context;
import io.grpc.Status;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/reproducer")
public class ReproducerResource {
  private static final Logger LOGGER = Logger.getLogger(ReproducerResource.class);

  @Inject StorageManagerServiceClient storageManagerServiceClient;
  @Inject SpiffeWorkloadApiClient spiffeWorkloadApiClient;

  @GET
  @Path("/load-table")
  @Produces(MediaType.TEXT_PLAIN)
  public Response loadTableLikeStorageCredentialFlow() {
    StringBuilder result = new StringBuilder();

    StorageCallResult beforeSvid = callStorageManager("before-svid");
    appendResult(result, beforeSvid);

    appendSvidTokenFetch(result);

    StorageCallResult afterSvid = callStorageManager("after-svid");
    appendResult(result, afterSvid);

    return Response.status(afterSvid.succeeded() ? 200 : 500).entity(result.toString()).build();
  }

  @GET
  @Path("/load-table-with-fork")
  @Produces(MediaType.TEXT_PLAIN)
  public Response loadTableLikeStorageCredentialFlowWithFork() {
    StringBuilder result = new StringBuilder();

    StorageCallResult beforeSvid = callStorageManagerWithFork("before-svid");
    appendResult(result, beforeSvid);

    appendSvidTokenFetch(result);

    StorageCallResult afterSvid = callStorageManagerWithFork("after-svid");
    appendResult(result, afterSvid);

    return Response.status(afterSvid.succeeded() ? 200 : 500).entity(result.toString()).build();
  }

  private StorageCallResult callStorageManager(String callName) {
    ContextState before = currentContextState();
    try {
      GetStorageReply reply = storageManagerServiceClient.getStorageConfig(callName);
      return new StorageCallResult(
          callName, true, before, currentContextState(), "OK", reply.getLocation());
    } catch (Exception exception) {
      Status status = Status.fromThrowable(exception);
      ContextState after = currentContextState();
      LOGGER.errorf(
          exception,
          "StorageManagerService/GetStorage failed. callName=%s before=%s after=%s",
          callName,
          before,
          after);
      return new StorageCallResult(
          callName, false, before, after, status.getCode().name(), exception.getMessage());
    }
  }

  private StorageCallResult callStorageManagerWithFork(String callName) {
    ContextState before = currentContextState();
    try {
      GetStorageReply reply =
          Context.current()
              .fork()
              .call(() -> storageManagerServiceClient.getStorageConfig(callName));
      return new StorageCallResult(
          callName, true, before, currentContextState(), "OK", reply.getLocation());
    } catch (Exception exception) {
      Status status = Status.fromThrowable(exception);
      ContextState after = currentContextState();
      LOGGER.errorf(
          exception,
          "StorageManagerService/GetStorage with fork failed. callName=%s before=%s after=%s",
          callName,
          before,
          after);
      return new StorageCallResult(
          callName, false, before, after, status.getCode().name(), exception.getMessage());
    }
  }

  private static void appendResult(StringBuilder result, StorageCallResult call) {
    result.append('\n').append("call=").append(call.callName()).append('\n');
    appendContext(result, "before", call.beforeStorageCall());
    appendContext(result, "after", call.afterStorageCall());
    result.append("succeeded=").append(call.succeeded()).append('\n');
    result.append("status=").append(call.status()).append('\n');
    result.append("message=").append(call.message()).append('\n');
  }

  private void appendSvidTokenFetch(StringBuilder result) {
    ContextState before = currentContextState();
    try {
      result
          .append('\n')
          .append("svidToken=")
          .append(spiffeWorkloadApiClient.fetchJwtSvid("sts.amazonaws.com"))
          .append('\n');
      result.append("svidTokenStatus=OK").append('\n');
    } catch (Exception exception) {
      Status status = Status.fromThrowable(exception);
      result.append('\n').append("svidTokenStatus=").append(status.getCode().name()).append('\n');
      result.append("svidTokenMessage=").append(exception.getMessage()).append('\n');
    }
    ContextState after = currentContextState();
    appendContext(result, "svidToken.before", before);
    appendContext(result, "svidToken.after", after);
  }

  private static void appendContext(StringBuilder result, String prefix, ContextState context) {
    result
        .append(prefix)
        .append(".duplicatedContext=")
        .append(context.duplicatedContext())
        .append('\n');
    result.append(prefix).append(".vertxContextId=").append(context.vertxContextId()).append('\n');
    result
        .append(prefix)
        .append(".currentContextId=")
        .append(context.currentContextId())
        .append('\n');
    result.append(prefix).append(".currentWasRoot=").append(context.currentWasRoot()).append('\n');
    result.append(prefix).append(".currentCancelled=").append(context.currentCancelled()).append('\n');
    result
        .append(prefix)
        .append(".vertxGrpcContextId=")
        .append(context.vertxGrpcContextId())
        .append('\n');
    result
        .append(prefix)
        .append(".vertxGrpcContextSameAsCurrent=")
        .append(context.vertxGrpcContextSameAsCurrent())
        .append('\n');
    result
        .append(prefix)
        .append(".vertxGrpcContextCancelled=")
        .append(context.vertxGrpcContextCancelled())
        .append('\n');
  }
}
