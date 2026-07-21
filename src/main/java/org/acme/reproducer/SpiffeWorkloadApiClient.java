package org.acme.reproducer;

import io.spiffe.workloadapi.DefaultWorkloadApiClient;
import io.spiffe.workloadapi.DefaultWorkloadApiClient.ClientOptions;
import io.spiffe.workloadapi.WorkloadApiClient;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class SpiffeWorkloadApiClient {
  @ConfigProperty(name = "spire-workload-api.endpoint")
  String spireWorkloadApiEndpoint;

  private WorkloadApiClient workloadApiClient;

  @PostConstruct
  void start() throws Exception {
    workloadApiClient =
        DefaultWorkloadApiClient.newClient(
            ClientOptions.builder().spiffeSocketPath(spireWorkloadApiEndpoint).build());
  }

  @PreDestroy
  void close() {
    try {
      workloadApiClient.close();
    } catch (IOException e) {
      throw new RuntimeException("Failed to close SPIFFE Workload API client", e);
    }
  }

  public String fetchJwtSvid(String audience) throws Exception {
    // The issue appears after this real SPIFFE call returns: its internal
    // CancellableContext is closed, but Quarkus can leave it in Vert.x GRPC_CONTEXT.
    return workloadApiClient.fetchJwtSvid(audience).getToken();
  }
}
