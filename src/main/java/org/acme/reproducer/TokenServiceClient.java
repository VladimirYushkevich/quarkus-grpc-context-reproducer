package org.acme.reproducer;

import org.acme.reproducer.grpc.FetchTokenReply;
import org.acme.reproducer.grpc.FetchTokenRequest;
import org.acme.reproducer.grpc.TokenServiceGrpc;

import io.grpc.Channel;
import io.grpc.Context;
import io.quarkus.grpc.GrpcClient;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class TokenServiceClient {
  @GrpcClient("token-service")
  Channel tokenServiceChannel;

  public String fetchToken(String audience) throws Exception {
    System.out.println("Before Context.current(): " +  Context.current());
    try (Context.CancellableContext cancellableContext = Context.current().withCancellation()) {
      // Closing this context cancels it; Quarkus should restore Context.ROOT before that happens.
      FetchTokenReply reply =
          cancellableContext.call(
              () ->
                  TokenServiceGrpc.newBlockingStub(tokenServiceChannel)
                      .fetchToken(FetchTokenRequest.newBuilder().setAudience(audience).build()));
      return reply.getToken();
    } finally {
      // !!! Context is different here. That is source of issue !!!
      System.out.println("After Context.current(): " +  Context.current());
    }
  }
}
