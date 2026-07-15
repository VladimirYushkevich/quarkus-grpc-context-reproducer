package org.acme.reproducer;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class ReproducerResourceTest {
  @Test
  void storageManagerCallFailsAfterCompletedCatalogGrpcResponse() {
    given()
        .when()
        .get("/reproducer/after-return")
        .then()
        .statusCode(500)
        .body(containsString("catalogCallDuplicatedContext=true"))
        .body(containsString("catalogCallCancelledAtStart=false"))
        .body(containsString("beforeStorageCallDuplicatedContext=true"))
        .body(containsString("beforeStorageCallWasRoot=false"))
        .body(containsString("beforeStorageCallCancelled=false"))
        .body(containsString("storageCallSucceeded=false"))
        .body(containsString("storageCallStatus=CANCELLED"))
        .body(containsString("CANCELLED: io.grpc.Context was cancelled without error"));
  }

  @Test
  void forkedStorageManagerCallUsesIndependentContextAfterCompletedCatalogGrpcResponse() {
    given()
        .queryParam("fork", true)
        .when()
        .get("/reproducer/after-return")
        .then()
        .statusCode(200)
        .body(containsString("catalogCallDuplicatedContext=true"))
        .body(containsString("beforeStorageCallDuplicatedContext=true"))
        .body(containsString("beforeStorageCallWasRoot=false"))
        .body(containsString("beforeStorageCallCancelled=false"))
        .body(containsString("storageCallSucceeded=true"))
        .body(containsString("storageCallStatus=OK"))
        .body(containsString("s3://bucket/table-location"));
  }
}
