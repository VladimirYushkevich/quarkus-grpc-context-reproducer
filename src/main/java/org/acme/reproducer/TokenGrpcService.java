package org.acme.reproducer;

import org.acme.reproducer.grpc.FetchTokenReply;
import org.acme.reproducer.grpc.FetchTokenRequest;
import org.acme.reproducer.grpc.TokenService;

import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Uni;

@GrpcService
@Blocking
public class TokenGrpcService implements TokenService {
  @Override
  public Uni<FetchTokenReply> fetchToken(FetchTokenRequest request) {
    return Uni.createFrom()
        .item(FetchTokenReply.newBuilder().setToken("token-for-" + request.getAudience()).build());
  }
}
