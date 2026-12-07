package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

/** Runs in the normal "mvn test" (unlike WarehouseEndpointIT), so it counts for coverage. */
@QuarkusTest
public class WarehouseEndpointTest {

  private static final String PATH = "warehouse";

  private static String body(String bu, String location, int capacity, int stock) {
    return "{\"businessUnitCode\":\"" + bu + "\",\"location\":\"" + location
        + "\",\"capacity\":" + capacity + ",\"stock\":" + stock + "}";
  }

  @Test
  void listsSeededWarehouses() {
    given().when().get(PATH).then().statusCode(200)
        .body(containsString("MWH.001"), containsString("MWH.012"), containsString("MWH.023"));
  }

  @Test
  void getsWarehouseById() {
    given().when().get(PATH + "/2").then().statusCode(200)
        .body("businessUnitCode", equalTo("MWH.012"))
        .body("location", equalTo("AMSTERDAM-001"));
  }

  @Test
  void unknownOrInvalidIdReturns404() {
    given().when().get(PATH + "/9999").then().statusCode(404);
    given().when().get(PATH + "/abc").then().statusCode(404);
    given().when().delete(PATH + "/9999").then().statusCode(404);
  }

  @Test
  void createReplaceAndArchiveLifecycle() {
    // create (EINDHOVEN-001: max 2 warehouses, capacity 70)
    given().contentType(ContentType.JSON).body(body("MWH.E01", "EINDHOVEN-001", 30, 5))
        .when().post(PATH)
        .then().statusCode(200)
        .body("businessUnitCode", equalTo("MWH.E01"))
        .body("capacity", equalTo(30));

    // replace: same stock, bigger capacity
    String newId = given().contentType(ContentType.JSON).body(body("MWH.E01", "EINDHOVEN-001", 35, 5))
        .when().post(PATH + "/MWH.E01/replacement")
        .then().statusCode(200)
        .body("capacity", equalTo(35))
        .extract().path("id");

    // archive
    given().when().delete(PATH + "/" + newId).then().statusCode(204);
    given().when().get(PATH + "/" + newId).then().statusCode(404);
    given().when().get(PATH).then().statusCode(200).body(not(containsString("MWH.E01")));
  }

  @Test
  void createValidationErrorsReturn400() {
    given().contentType(ContentType.JSON).body(body("MWH.001", "AMSTERDAM-002", 10, 1))
        .when().post(PATH).then().statusCode(400);                    // duplicate BU code
    given().contentType(ContentType.JSON).body(body("MWH.X01", "UNKNOWN-001", 10, 1))
        .when().post(PATH).then().statusCode(400);                    // invalid location
    given().contentType(ContentType.JSON).body(body("MWH.X02", "ZWOLLE-001", 10, 1))
        .when().post(PATH).then().statusCode(400);                    // ZWOLLE-001 is full
    given().contentType(ContentType.JSON).body(body("MWH.X03", "AMSTERDAM-002", 80, 1))
        .when().post(PATH).then().statusCode(400);                    // over location capacity
    given().contentType(ContentType.JSON).body(body("MWH.X04", "AMSTERDAM-002", 10, 20))
        .when().post(PATH).then().statusCode(400);                    // stock > capacity
  }

  @Test
  void replaceValidationErrors() {
    given().contentType(ContentType.JSON).body(body("MWH.999", "ZWOLLE-001", 30, 10))
        .when().post(PATH + "/MWH.999/replacement").then().statusCode(404);   // unknown BU
    given().contentType(ContentType.JSON).body(body("MWH.023", "TILBURG-001", 30, 99))
        .when().post(PATH + "/MWH.023/replacement").then().statusCode(400);   // stock mismatch
    given().contentType(ContentType.JSON).body(body("MWH.023", "TILBURG-001", 10, 27))
        .when().post(PATH + "/MWH.023/replacement").then().statusCode(400);   // capacity < stock
  }
}
