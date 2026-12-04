package it.itsincom.web;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;

@QuarkusTest
class HealthResourceTest {
    @Test
    void healthReturnsOkWithoutAuthentication() {
        given()
                .when().get("/api/health")
                .then()
                .statusCode(200)
                .contentType("application/json")
                .body("status", is("ok"));
    }
}
