package org.acme.reproducer;

import org.acme.reproducer.grpc.GetStorageReply;
import org.acme.reproducer.grpc.GetStorageRequest;
import org.acme.reproducer.grpc.StorageManagerService;

import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Uni;

@GrpcService
@Blocking
public class StorageManagerGrpcService implements StorageManagerService {
  @Override
  public Uni<GetStorageReply> getStorage(GetStorageRequest request) {
    return Uni.createFrom()
        .item(GetStorageReply.newBuilder().setLocation("s3://bucket/" + request.getName()).build());
  }
}
