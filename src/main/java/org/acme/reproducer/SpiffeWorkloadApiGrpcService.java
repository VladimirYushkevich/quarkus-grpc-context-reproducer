package org.acme.reproducer;

import io.grpc.stub.StreamObserver;
import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import io.spiffe.workloadapi.grpc.SpiffeWorkloadAPIGrpc;
import io.spiffe.workloadapi.grpc.Workload;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@GrpcService
@Blocking
public class SpiffeWorkloadApiGrpcService
    extends SpiffeWorkloadAPIGrpc.SpiffeWorkloadAPIImplBase {
  private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
  private static final String SPIFFE_ID = "spiffe://example.org/ns/default/sa/dremiocatalog";

  @Override
  public void fetchJWTSVID(
      Workload.JWTSVIDRequest request, StreamObserver<Workload.JWTSVIDResponse> responseObserver) {
    String audience = request.getAudienceList().isEmpty() ? "sts.amazonaws.com" : request.getAudience(0);
    Workload.JWTSVID svid =
        Workload.JWTSVID.newBuilder()
            .setSpiffeId(SPIFFE_ID)
            .setSvid(jwtSvidToken(audience))
            .build();

    responseObserver.onNext(Workload.JWTSVIDResponse.newBuilder().addSvids(svid).build());
    responseObserver.onCompleted();
  }

  private static String jwtSvidToken(String audience) {
    return base64Json("{\"alg\":\"RS256\",\"typ\":\"JWT\"}")
        + "."
        + base64Json(
            "{\"sub\":\""
                + SPIFFE_ID
                + "\",\"aud\":[\""
                + audience
                + "\"],\"iat\":0,\"exp\":4102444800}")
        + "."
        + base64("signature");
  }

  private static String base64Json(String value) {
    return base64(value);
  }

  private static String base64(String value) {
    return BASE64_URL_ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
  }
}
