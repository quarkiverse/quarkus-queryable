package org.acme.inventory;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;

@QuarkusTest
class ProductResourceTest {

    @Test
    void customResourceWorksWithoutOpenApi() {
        given().contentType(ContentType.JSON).body("{\"name\":\"autonomous\"}")
                .post("/api/custom-items").then().statusCode(202);
        given().get("/api/custom-items/events").then().statusCode(200).body("$", hasSize(0));

        long id = ((Number) given().contentType(ContentType.JSON)
                .body("{\"name\":\"custom\"}")
                .post("/api/custom-items").then().statusCode(201).header("X-Override", "create")
                .extract().path("id")).longValue();
        given().get("/api/custom-items/" + id).then().statusCode(200).header("X-Override", "get")
                .body("name", equalTo("custom"));
        given().contentType(ContentType.JSON).body("{\"id\":" + id + ",\"name\":\"updated\"}")
                .put("/api/custom-items/" + id).then().statusCode(204).header("X-Override", "update");
        given().queryParam("like.name", "updated").get("/api/custom-items").then().statusCode(200)
                .header("X-Override", "list").header("listSize", "1")
                .body("$", hasSize(1)).body("[0].name", equalTo("updated"));
        given().queryParam("filter.names", "updated").queryParam("filter.contributor", "updated")
                .get("/api/custom-items").then().statusCode(200)
                .header("listSize", "1").body("$", hasSize(1));
        given().queryParam("filter.names", "updated").queryParam("filter.contributor", "other")
                .get("/api/custom-items").then().statusCode(200)
                .header("listSize", "0").body("$", hasSize(0));
        given().get("/api/custom-items/groups/updated/items").then().statusCode(200)
                .body("$", hasSize(1)).body("[0].name", equalTo("updated"));
        given().multiPart("file", "item.txt", "uploaded", "text/plain")
                .post("/api/custom-items/upload").then().statusCode(200).body(equalTo("uploaded"));
        given().get("/api/custom-items/ping").then().statusCode(200).body(equalTo("pong"));
        given().delete("/api/custom-items/" + id).then().statusCode(204).header("X-Override", "delete");
        given().get("/api/custom-items/events").then().statusCode(200)
                .body("$", hasItems("BEFORE:CREATE", "BEFORE:FETCH", "BEFORE:UPDATE", "PRE_UPDATE:updated",
                        "BEFORE:LIST", "POST_LIST:1", "BEFORE:DELETE"));
    }

    @Test
    void extensionWorksAsAnExternalDependency() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name":"Quarkus mug","price":19.90,"active":true,"visibility":"PUBLIC",
                         "tags":"react,java","availableOn":"2026-03-10T23:59:59Z","labels":["mug","gift"]}
                        """)
                .post("/api/products")
                .then()
                .statusCode(201);

        given()
                .queryParam("like.name", "mug")
                .get("/api/products")
                .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].name", equalTo("Quarkus mug"));

        given().queryParam("like.tags", "missing,java")
                .get("/api/products")
                .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .header("listSize", "1");

        given().queryParam("min.price", "20")
                .get("/api/products")
                .then().statusCode(200)
                .body("$", hasSize(0))
                .header("listSize", "0");

        given().queryParam("min.price", "19")
                .get("/api/products")
                .then().statusCode(200)
                .body("$", hasSize(1))
                .header("listSize", "1");

        given().queryParam("obj.visibility", "PRIVATE")
                .get("/api/products")
                .then().statusCode(200)
                .body("$", hasSize(1))
                .header("listSize", "1");

        given().queryParam("or.like.name", "missing", "mug")
                .queryParam("or.obj.price", "0")
                .get("/api/products")
                .then().statusCode(200)
                .body("$", hasSize(1))
                .header("listSize", "1");

        given().queryParam("obj.labels", "gift")
                .queryParam("efrom.availableOn", "2026-03-10")
                .queryParam("eto.availableOn", "2026-03-10")
                .get("/api/products")
                .then().statusCode(200)
                .body("$", hasSize(1))
                .header("listSize", "1");

        given().queryParam("only.premium", "")
                .get("/api/products")
                .then().statusCode(200)
                .body("$", hasSize(0))
                .header("listSize", "0");

        given().get("/api/products/count")
                .then()
                .statusCode(200)
                .body(equalTo("1"));
    }
}
