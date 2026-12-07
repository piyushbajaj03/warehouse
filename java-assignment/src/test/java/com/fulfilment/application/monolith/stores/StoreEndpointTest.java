package com.fulfilment.application.monolith.stores;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class StoreEndpointTest {

  private static final String PATH = "store";

  @Test
  void listsAndGetsSeededStores() {
    given().when().get(PATH).then().statusCode(200)
        .body(containsString("TONSTAD"), containsString("KALLAX"), containsString("BESTÅ"));
    given().when().get(PATH + "/1").then().statusCode(200).body("name", equalTo("TONSTAD"));
  }

  @Test
  void createUpdatePatchDelete() {
    Integer id = given().contentType(ContentType.JSON)
        .body("{\"name\":\"HEMNES\",\"quantityProductsInStock\":4}")
        .when().post(PATH)
        .then().statusCode(201).body("name", equalTo("HEMNES"))
        .extract().path("id");

    given().contentType(ContentType.JSON)
        .body("{\"name\":\"HEMNES-2\",\"quantityProductsInStock\":8}")
        .when().put(PATH + "/" + id)
        .then().statusCode(200)
        .body("name", equalTo("HEMNES-2")).body("quantityProductsInStock", equalTo(8));

    given().contentType(ContentType.JSON)
        .body("{\"name\":\"HEMNES-3\",\"quantityProductsInStock\":9}")
        .when().patch(PATH + "/" + id)
        .then().statusCode(200)
        .body("name", equalTo("HEMNES-3")).body("quantityProductsInStock", equalTo(9));

    // PATCH without quantity keeps the old quantity
    given().contentType(ContentType.JSON)
        .body("{\"name\":\"HEMNES-4\"}")
        .when().patch(PATH + "/" + id)
        .then().statusCode(200)
        .body("name", equalTo("HEMNES-4")).body("quantityProductsInStock", equalTo(9));

    given().when().delete(PATH + "/" + id).then().statusCode(204);
    given().when().get(PATH + "/" + id).then().statusCode(404);
  }

  @Test
  void errorCases() {
    given().when().get(PATH + "/9999").then().statusCode(404)
        .body("error", containsString("does not exist"));
    given().when().delete(PATH + "/9999").then().statusCode(404);

    given().contentType(ContentType.JSON).body("{\"id\":50,\"name\":\"X\"}")
        .when().post(PATH).then().statusCode(422);

    given().contentType(ContentType.JSON).body("{\"quantityProductsInStock\":1}")
        .when().put(PATH + "/1").then().statusCode(422);
    given().contentType(ContentType.JSON).body("{\"name\":\"X\"}")
        .when().put(PATH + "/9999").then().statusCode(404);

    given().contentType(ContentType.JSON).body("{\"quantityProductsInStock\":1}")
        .when().patch(PATH + "/1").then().statusCode(422);
    given().contentType(ContentType.JSON).body("{\"name\":\"X\"}")
        .when().patch(PATH + "/9999").then().statusCode(404);
  }
}
