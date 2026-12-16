package io.quarkiverse.queryable.example;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class QueryableMultimoduleTest {

    @Test
    void generatesCrudAndFilteredCollectionsAcrossModules() {
        for (String module : new String[] { "local", "a", "b" }) {
            String path = "/test/multimodule/" + module;
            long id = ((Number) given().contentType(ContentType.JSON).body("{\"name\":\"match-" + module + "\"}")
                    .post(path).then().statusCode(201).extract().path("id")).longValue();
            given().contentType(ContentType.JSON).body("{\"name\":\"other-" + module + "\"}")
                    .post(path).then().statusCode(201);

            given().get(path + "/" + id).then().statusCode(200).body("name", equalTo("match-" + module));
            given().queryParam("like.name", "match").get(path).then().statusCode(200)
                    .header("listSize", "1").body("$", hasSize(1)).body("[0].name", equalTo("match-" + module));
            given().get(path + "/count").then().statusCode(200).body(equalTo("2"));
        }
    }
}
