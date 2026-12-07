package com.fulfilment.application.monolith.products;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.core.IsNot.not;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class ProductEndpointTest {

  private static final String PATH = "product";

  @Test
  public void testCrudProduct() {
    // List all, should have all 3 products the database has initially:
    given()
        .when()
        .get(PATH)
        .then()
        .statusCode(200)
        .body(containsString("TONSTAD"), containsString("KALLAX"), containsString("BESTÅ"));

    // Delete the TONSTAD:
    given().when().delete(PATH + "/1").then().statusCode(204);

    // List all, TONSTAD should be missing now:
    given()
        .when()
        .get(PATH)
        .then()
        .statusCode(200)
        .body(not(containsString("TONSTAD")), containsString("KALLAX"), containsString("BESTÅ"));
  }

  @Test
  public void testCreateGetUpdateDelete() {
    Integer id = given().contentType(ContentType.JSON)
        .body("{\"name\":\"MALM\",\"description\":\"bed\",\"price\":99.5,\"stock\":7}")
        .when().post(PATH)
        .then().statusCode(201).body("name", equalTo("MALM"))
        .extract().path("id");

    given().when().get(PATH + "/" + id).then().statusCode(200).body("stock", equalTo(7));

    given().contentType(ContentType.JSON)
        .body("{\"name\":\"MALM-2\",\"description\":\"big bed\",\"price\":120,\"stock\":3}")
        .when().put(PATH + "/" + id)
        .then().statusCode(200).body("name", equalTo("MALM-2")).body("stock", equalTo(3));

    given().when().delete(PATH + "/" + id).then().statusCode(204);
    given().when().get(PATH + "/" + id).then().statusCode(404);
  }

  @Test
  public void testErrorCases() {
    given().when().get(PATH + "/9999").then().statusCode(404)
        .body("error", containsString("does not exist"));
    given().when().delete(PATH + "/9999").then().statusCode(404);

    given().contentType(ContentType.JSON).body("{\"id\":50,\"name\":\"X\",\"stock\":1}")
        .when().post(PATH).then().statusCode(422);                       // id must not be set

    given().contentType(ContentType.JSON).body("{\"stock\":1}")
        .when().put(PATH + "/2").then().statusCode(422);                 // name missing

    given().contentType(ContentType.JSON).body("{\"name\":\"X\",\"stock\":1}")
        .when().put(PATH + "/9999").then().statusCode(404);
  }
}
