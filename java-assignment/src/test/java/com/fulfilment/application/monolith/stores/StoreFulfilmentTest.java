package com.fulfilment.application.monolith.stores;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class StoreFulfilmentTest {

  private static String store(String name, String fulfilmentsJson) {
    return "{\"name\":\"" + name + "\",\"quantityProductsInStock\":5"
        + (fulfilmentsJson == null ? "" : ",\"fulfilments\":" + fulfilmentsJson) + "}";
  }

  private static String link(long productId, String warehouse) {
    return "{\"productId\":" + productId + ",\"warehouseBusinessUnitCode\":\"" + warehouse + "\"}";
  }

  private static void put(long id, String body, int expectedStatus) {
    given().contentType(ContentType.JSON).body(body)
        .when().put("store/" + id).then().statusCode(expectedStatus);
  }

  private static long newProduct() {
    Integer id = given().contentType(ContentType.JSON)
        .body("{\"name\":\"P-" + UUID.randomUUID().toString().substring(0, 8) + "\",\"stock\":1}")
        .when().post("product").then().statusCode(201).extract().path("id");
    return id;
  }

  private static String newWarehouse(String businessUnitCode) {
    // AMSTERDAM-001 allows 5 warehouses / capacity 100
    return given().contentType(ContentType.JSON)
        .body("{\"businessUnitCode\":\"" + businessUnitCode + "\",\"location\":\"AMSTERDAM-001\","
            + "\"capacity\":10,\"stock\":1}")
        .when().post("warehouse").then().statusCode(201).extract().path("id");
  }

  @AfterEach
  void reset() {
    put(2, store("KALLAX", "[]"), 200);
    put(3, store("BESTÅ", "[]"), 200);
  }

  // ---------- Constraint 1 ----------
  @Test
  void productMaxTwoWarehousesPerStore() {
    put(2, store("KALLAX", "[" + link(2, "MWH.001") + "," + link(2, "MWH.012") + "]"), 200);

    given().contentType(ContentType.JSON)
        .body(store("KALLAX", "[" + link(2, "MWH.001") + "," + link(2, "MWH.012") + ","
            + link(2, "MWH.023") + "]"))
        .when().put("store/2")
        .then().statusCode(409).body("error", containsString("max 2 warehouses"));
  }


  // ---------- Constraint 3 ----------
  @Test
  void warehouseMaxFiveProductTypes() {
    long p0 = newProduct(), p1 = newProduct(), p2 = newProduct(), p3 = newProduct();

    put(2, store("KALLAX", "[" + link(2, "MWH.001") + "," + link(3, "MWH.001") + ","
        + link(p0, "MWH.001") + "," + link(p1, "MWH.001") + "," + link(p2, "MWH.001") + "]"), 200);

    given().contentType(ContentType.JSON)
        .body(store("BESTÅ", "[" + link(p3, "MWH.001") + "]"))
        .when().put("store/3")
        .then().statusCode(409).body("error", containsString("max 5 product types"));
  }

  @Test
  void resavingSameStoreDoesNotCountItsOwnLinksTwice() {
    long p1 = newProduct(), p2 = newProduct(), p3 = newProduct();
    String five = "[" + link(2, "MWH.001") + "," + link(3, "MWH.001") + "," + link(p1, "MWH.001")
        + "," + link(p2, "MWH.001") + "," + link(p3, "MWH.001") + "]";

    put(2, store("KALLAX", five), 200);
    put(2, store("KALLAX", five), 200);
  }

  // ---------- Boundaries ----------
  @Test
  void exactlyAtLimitsIsAllowed() {
    put(2, store("KALLAX", "[" + link(2, "MWH.001") + "," + link(2, "MWH.012") + ","
        + link(3, "MWH.023") + "]"), 200);

    given().when().get("store/2").then().statusCode(200).body("fulfilments", hasSize(3));
  }

  // ---------- Optional key ----------
  @Test
  void missingKeyKeepsExistingLinks() {
    put(2, store("KALLAX", "[" + link(2, "MWH.001") + "]"), 200);
    put(2, store("KALLAX", null), 200);

    given().when().get("store/2").then().statusCode(200).body("fulfilments", hasSize(1));
  }

  @Test
  void emptyListClearsLinks() {
    put(2, store("KALLAX", "[" + link(2, "MWH.001") + "]"), 200);
    put(2, store("KALLAX", "[]"), 200);

    given().when().get("store/2").then().statusCode(200).body("fulfilments", hasSize(0));
  }

  // ---------- Create / Patch ----------
  @Test
  void createStoreWithValidFulfilments() {
    Integer id = given().contentType(ContentType.JSON)
        .body(store("FULFIL-NEW", "[" + link(2, "MWH.001") + "]"))
        .when().post("store")
        .then().statusCode(201).body("fulfilments", hasSize(1))
        .extract().path("id");

    given().when().delete("store/" + id).then().statusCode(204);
  }

  @Test
  void createStoreViolatingConstraintIsRejectedAndNotSaved() {
    given().contentType(ContentType.JSON)
        .body(store("FULFIL-BAD", "[" + link(2, "MWH.001") + "," + link(2, "MWH.012") + ","
            + link(2, "MWH.023") + "]"))
        .when().post("store")
        .then().statusCode(409);

    given().when().get("store").then().statusCode(200).body(not(containsString("FULFIL-BAD")));
  }

  @Test
  void patchValidatesAndReplacesFulfilments() {
    given().contentType(ContentType.JSON)
        .body(store("KALLAX", "[" + link(2, "MWH.001") + "]"))
        .when().patch("store/2")
        .then().statusCode(200).body("fulfilments", hasSize(1));

    given().contentType(ContentType.JSON)
        .body(store("KALLAX", "[" + link(2, "MWH.001") + "," + link(2, "MWH.012") + ","
            + link(2, "MWH.023") + "]"))
        .when().patch("store/2")
        .then().statusCode(409).body("error", containsString("max 2 warehouses"));
  }

  // ---------- Rollback ----------
  @Test
  void rejectedUpdateKeepsPreviousLinks() {
    put(2, store("KALLAX", "[" + link(2, "MWH.001") + "]"), 200);
    put(2, store("KALLAX", "[" + link(2, "MWH.001") + "," + link(2, "MWH.012") + ","
        + link(2, "MWH.023") + "]"), 409);

    given().when().get("store/2").then().statusCode(200)
        .body("fulfilments", hasSize(1))
        .body("fulfilments[0].warehouseBusinessUnitCode", equalTo("MWH.001"));
  }

  // ---------- Input validation ----------
  @Test
  void unknownProductOrWarehouseReturns404() {
    put(2, store("KALLAX", "[" + link(999, "MWH.001") + "]"), 404);
    put(2, store("KALLAX", "[" + link(2, "UNKNOWN") + "]"), 404);
  }

  @Test
  void duplicateLinkReturns422() {
    given().contentType(ContentType.JSON)
        .body(store("KALLAX", "[" + link(2, "MWH.001") + "," + link(2, "MWH.001") + "]"))
        .when().put("store/2")
        .then().statusCode(422).body("error", containsString("Duplicate fulfilment"));
  }

  @Test
  void missingFieldsReturn422() {
    put(2, store("KALLAX", "[{\"productId\":2}]"), 422);
    put(2, store("KALLAX", "[{\"warehouseBusinessUnitCode\":\"MWH.001\"}]"), 422);
    put(2, store("KALLAX", "[{\"productId\":2,\"warehouseBusinessUnitCode\":\" \"}]"), 422);
    put(2, store("KALLAX", "[null]"), 422);
  }

  // ---------- Cleanup on delete / archive ----------
  @Test
  void deletingProductRemovesItsLinks() {
    long p = newProduct();
    put(2, store("KALLAX", "[" + link(p, "MWH.001") + "]"), 200);

    given().when().delete("product/" + p).then().statusCode(204);

    given().when().get("store/2").then().statusCode(200).body("fulfilments", hasSize(0));
  }


  @Test
  void deletingStoreFreesWarehouseProductSlots() {
    long p1 = newProduct(), p2 = newProduct(), p3 = newProduct(), p4 = newProduct();

    Integer tempStore = given().contentType(ContentType.JSON)
        .body(store("FULFIL-TMP", "[" + link(2, "MWH.012") + "," + link(3, "MWH.012") + ","
            + link(p1, "MWH.012") + "," + link(p2, "MWH.012") + "," + link(p3, "MWH.012") + "]"))
        .when().post("store").then().statusCode(201).extract().path("id");

    put(2, store("KALLAX", "[" + link(p4, "MWH.012") + "]"), 409);

    given().when().delete("store/" + tempStore).then().statusCode(204);

    put(2, store("KALLAX", "[" + link(p4, "MWH.012") + "]"), 200);
  }
}
