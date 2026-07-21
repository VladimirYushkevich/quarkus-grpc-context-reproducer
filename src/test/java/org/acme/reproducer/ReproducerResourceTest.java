package org.acme.reproducer;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class ReproducerResourceTest {
  @Test
  void repeatedStorageManagerCallsCanInheritCancelledGrpcContextInOneRestRequest() {
    given()
        .when()
        .get("/reproducer/load-table")
        .then()
        .statusCode(500)
        .body(containsString("call=before-svid"))
        .body(containsString("status=OK"))
        .body(containsString("svidTokenStatus=OK"))
        .body(containsString("call=after-svid"))
        .body(containsString("before.currentWasRoot=false"))
        .body(containsString("before.currentCancelled=true"))
        .body(containsString("before.vertxGrpcContextSameAsCurrent=true"))
        .body(containsString("before.vertxGrpcContextCancelled=true"))
        .body(containsString("status=CANCELLED"))
        .body(containsString("CANCELLED: io.grpc.Context was cancelled without error"));
  }

  @Test
  void forkedStorageManagerCallsUseIndependentContextInOneRestRequest() {
    given()
        .when()
        .get("/reproducer/load-table-with-fork")
        .then()
        .statusCode(200)
        .body(containsString("call=before-svid"))
        .body(containsString("svidTokenStatus=OK"))
        .body(containsString("call=after-svid"))
        .body(containsString("succeeded=true"))
        .body(containsString("status=OK"))
        .body(containsString("s3://bucket/after-svid"));
  }
}
