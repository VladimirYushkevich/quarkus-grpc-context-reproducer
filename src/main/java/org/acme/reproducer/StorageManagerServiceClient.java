package org.acme.reproducer;

import org.acme.reproducer.grpc.GetStorageReply;
import org.acme.reproducer.grpc.GetStorageRequest;
import org.acme.reproducer.grpc.StorageManagerServiceGrpc;

import io.grpc.Channel;
import io.quarkus.grpc.GrpcClient;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class StorageManagerServiceClient {
  @GrpcClient("storage-manager")
  Channel storageManagerChannel;

  public GetStorageReply getStorageConfig(String name) {
    return loadStorageConfig(name);
  }

  private GetStorageReply loadStorageConfig(String name) {
    // Mirrors DCS: the blocking stub inherits Context.current().
    return StorageManagerServiceGrpc.newBlockingStub(storageManagerChannel)
        .getStorage(GetStorageRequest.newBuilder().setName(name).build());
  }
}
