package io.quarkiverse.queryable.example;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;

@QuarkusTest
class QueryableCustomResourceTest {

    @BeforeEach
    void resetAudit() {
        given().delete("/test/audit").then().statusCode(204);
    }

    @Test
    void customCrudHandlersCanProceedAndRetainRestDataStatuses() {
        long id = ((Number) given().contentType(ContentType.JSON).header("X-Custom-Value", "received")
                .body("""
                        {"name":"default proceed","memberships":["team-a"]}
                        """)
                .post("/api/queryable-records").then()
                .statusCode(201)
                .header("X-Queryable-Create", "received")
                .extract().path("id")).longValue();

        try {
            given().get("/api/queryable-records/" + id).then()
                    .statusCode(200)
                    .header("X-Queryable-Get", "handled")
                    .body("name", equalTo("default proceed"));

            given().contentType(ContentType.JSON)
                    .body("""
                            {"id":%d,"name":"updated","memberships":["team-b"]}
                            """.formatted(id))
                    .put("/api/queryable-records/" + id).then()
                    .statusCode(204)
                    .header("X-Queryable-Update", "handled");

            given().queryParam("obj.name", "updated")
                    .get("/api/queryable-records").then()
                    .statusCode(200)
                    .header("X-Queryable-List", "handled")
                    .header("listSize", "1")
                    .body("$", hasSize(1));

            given().delete("/api/queryable-records/" + id).then()
                    .statusCode(204)
                    .header("X-Queryable-Delete", "handled");
            given().get("/api/queryable-records/" + id).then().statusCode(404);
        } finally {
            given().delete("/api/queryable-records/" + id);
        }

        List<String> events = given().get("/test/audit").then().statusCode(200)
                .extract().jsonPath().getList("$");
        org.junit.jupiter.api.Assertions.assertTrue(events.contains("RECORD:BEFORE:CREATE"));
        org.junit.jupiter.api.Assertions.assertEquals(1,
                events.stream().filter("RESOURCE:PRE_CREATE"::equals).count());
        org.junit.jupiter.api.Assertions.assertTrue(events.contains("RECORD:AFTER:CREATE"));
        org.junit.jupiter.api.Assertions.assertTrue(events.contains("RECORD:BEFORE:UPDATE"));
        org.junit.jupiter.api.Assertions.assertTrue(events.contains("RECORD:AFTER:UPDATE"));
        org.junit.jupiter.api.Assertions.assertTrue(events.contains("RECORD:BEFORE:DELETE"));
        org.junit.jupiter.api.Assertions.assertTrue(events.contains("RECORD:AFTER:DELETE"));
        org.junit.jupiter.api.Assertions.assertTrue(events.contains("RECORD:BEFORE:LIST"));
        org.junit.jupiter.api.Assertions.assertTrue(events.contains("RECORD:BEFORE:FETCH"));
        org.junit.jupiter.api.Assertions.assertTrue(events.contains("RECORD:AFTER:FETCH"));
    }

    @Test
    void queryableMembershipFiltersWorkWithLazyCollections() {
        long first = createRecord("lazy-membership-a", "lazy-a");
        long second = createRecord("lazy-membership-b", "lazy-b");
        try {
            given().queryParam("obj.memberships", "lazy-a")
                    .get("/api/queryable-records").then()
                    .statusCode(200)
                    .header("listSize", "1")
                    .body("$", hasSize(1))
                    .body("[0].name", equalTo("lazy-membership-a"));
            given().queryParam("not.memberships", "lazy-a")
                    .get("/api/queryable-records").then()
                    .statusCode(200)
                    .header("listSize", "1")
                    .body("[0].name", equalTo("lazy-membership-b"));
        } finally {
            given().delete("/api/queryable-records/" + first);
            given().delete("/api/queryable-records/" + second);
        }
    }

    @Test
    void hibernateFiltersFromResourceAndContributorApplyBeforePaginationAndCount() {
        long first = createRecordWithTeam("filter-record-a", "team-a");
        long second = createRecordWithTeam("filter-record-b", "team-a");
        long third = createRecordWithTeam("filter-record-c", "team-b");
        try {
            given().queryParam("test.team", "team-a")
                    .queryParam("test.contributor", "team-a")
                    .queryParam("test.ids", first + "," + second + "," + third)
                    .queryParam("orderBy", "name")
                    .queryParam("pageSize", "1")
                    .queryParam("startRow", "1")
                    .get("/api/queryable-records").then()
                    .statusCode(200).header("listSize", "2")
                    .header("X-Queryable-List", "handled")
                    .body("$", hasSize(1)).body("[0].name", equalTo("filter-record-b"));

            given().queryParam("test.contributor", "team-b")
                    .queryParam("obj.name", "filter-record-c")
                    .get("/api/queryable-records").then()
                    .statusCode(200).header("listSize", "1")
                    .body("$", hasSize(1)).body("[0].name", equalTo("filter-record-c"));

            given().queryParam("test.team", "team-a").queryParam("mapped.team", "team-b")
                    .get("/api/queryable-records").then().statusCode(500);
            given().queryParam("obj.name", "filter-record-c")
                    .get("/api/queryable-records").then()
                    .statusCode(200).header("listSize", "1");
        } finally {
            given().delete("/api/queryable-records/" + first);
            given().delete("/api/queryable-records/" + second);
            given().delete("/api/queryable-records/" + third);
        }
    }

    @Test
    void interfaceDefaultMethodsProceedWithoutResourceOverrides() {
        long id = ((Number) given().contentType(ContentType.JSON)
                .body("""
                        {"name":"interface defaults","memberships":["default"]}
                        """)
                .post("/api/default-queryable-records").then().statusCode(201)
                .extract().path("id")).longValue();
        try {
            given().get("/api/default-queryable-records/" + id).then()
                    .statusCode(200).body("name", equalTo("interface defaults"));
            given().contentType(ContentType.JSON)
                    .body("""
                            {"id":%d,"name":"interface defaults updated","memberships":["default"]}
                            """.formatted(id))
                    .put("/api/default-queryable-records/" + id).then().statusCode(204);
            given().queryParam("obj.name", "interface defaults updated")
                    .get("/api/default-queryable-records")
                    .then().statusCode(200).header("listSize", "1").body("$", hasSize(1));
            given().delete("/api/default-queryable-records/" + id).then().statusCode(204);
        } finally {
            given().delete("/api/default-queryable-records/" + id);
        }
    }

    @Test
    void autonomousOverrideDoesNotTriggerDefaultLifecycle() {
        given().contentType(ContentType.JSON).body("{\"name\":\"autonomous\"}")
                .post("/api/queryable-records").then().statusCode(202);
        given().get("/test/audit").then().statusCode(200).body("$", hasSize(0));
    }

    @Test
    void defaultOperationCannotProceedTwice() {
        given().get("/api/queryable-records/-1").then().statusCode(500);
    }

    @Test
    void writesDoNotTriggerFetchCallbacks() {
        long id = createRecord("update callbacks", "team");
        try {
            given().delete("/test/audit").then().statusCode(204);
            given().contentType(ContentType.JSON)
                    .body("{\"id\":" + id + ",\"name\":\"updated\"}")
                    .put("/api/queryable-records/" + id).then().statusCode(204);
            List<String> events = given().get("/test/audit").then().statusCode(200)
                    .extract().jsonPath().getList("$");
            org.junit.jupiter.api.Assertions.assertFalse(events.contains("RECORD:BEFORE:FETCH"));
            given().delete("/test/audit").then().statusCode(204);
            given().delete("/api/queryable-records/" + id).then().statusCode(204);
            events = given().get("/test/audit").then().statusCode(200)
                    .extract().jsonPath().getList("$");
            org.junit.jupiter.api.Assertions.assertFalse(events.contains("RECORD:BEFORE:FETCH"));
        } finally {
            given().delete("/api/queryable-records/" + id);
        }
    }

    @Test
    void additionalMultipartRoutesRemainAvailableAndOpenApiTagsStayGrouped() {
        given().multiPart("name", "multipart record")
                .multiPart("file", "record.txt", "uploaded text", "text/plain")
                .post("/api/queryable-records/upload").then()
                .statusCode(201)
                .body("name", equalTo("multipart record"))
                .body("uploadedContent", equalTo("uploaded text"));

        String openApi = given().accept(ContentType.JSON)
                .get("/q/openapi").then().statusCode(200).extract().asString();
        JsonPath document = JsonPath.from(openApi);
        org.junit.jupiter.api.Assertions.assertEquals(List.of("Queryable records"),
                document.getList("paths['/api/queryable-records'].get.tags"));
        org.junit.jupiter.api.Assertions.assertEquals(List.of("Queryable records"),
                document.getList("paths['/api/queryable-records'].post.tags"));
        org.junit.jupiter.api.Assertions.assertEquals("Create a queryable record",
                document.getString("paths['/api/queryable-records'].post.summary"));
        org.junit.jupiter.api.Assertions.assertEquals(List.of("Queryable records"),
                document.getList("paths['/api/queryable-records/{id}'].put.tags"));
        org.junit.jupiter.api.Assertions.assertEquals(List.of("Queryable records"),
                document.getList("paths['/api/queryable-records/upload'].post.tags"));
        org.junit.jupiter.api.Assertions.assertEquals(List.of("DefaultQueryableRecord"),
                document.getList("paths['/api/default-queryable-records'].get.tags"));
        org.junit.jupiter.api.Assertions.assertEquals(List.of("DefaultQueryableRecord"),
                document.getList("paths['/api/default-queryable-records/ping'].get.tags"));
        org.junit.jupiter.api.Assertions.assertEquals(List.of("Queryable records"),
                document.getList("paths['/api/queryable-records/{id}'].get.tags"));
        org.junit.jupiter.api.Assertions.assertEquals(List.of("Queryable records"),
                document.getList("paths['/api/queryable-records/{id}'].delete.tags"));
        org.junit.jupiter.api.Assertions.assertEquals(List.of("Unrelated"),
                document.getList("paths['/api/manual-queryable-records/unrelated'].get.tags"));

        List<String> events = given().get("/test/audit").then().statusCode(200)
                .extract().jsonPath().getList("$");
        org.junit.jupiter.api.Assertions.assertTrue(events.stream().anyMatch(event -> event.startsWith("UPLOAD:")));
    }

    @Test
    void defaultRoutesKeepExistingEntityResourcesUnchanged() {
        given().get("/api/default-queryable-records/ping").then().statusCode(200).body(equalTo("pong"));
        given().get("/api/v1/customers").then()
                .statusCode(401);
        given().auth().preemptive().basic("alice", "secret")
                .get("/api/v1/customers/1").then().statusCode(200);
        given().auth().preemptive().basic("alice", "secret")
                .get("/api/v1/customers").then().statusCode(200);
    }

    @Test
    void annotatedMethodsTakePrecedenceAndExposeAdditionalRoutes() {
        given().get("/api/manual-queryable-records").then().statusCode(200).body(equalTo("manual list"));
        given().post("/api/manual-queryable-records").then().statusCode(200).body(equalTo("manual create"));
        given().put("/api/manual-queryable-records/42").then().statusCode(200).body(equalTo("manual update 42"));
        given().delete("/api/manual-queryable-records/42").then().statusCode(200).body(equalTo("manual delete 42"));
        given().get("/api/manual-queryable-records/count").then().statusCode(200);
        given().get("/api/manual-queryable-records/999999").then().statusCode(404);
        given().get("/api/manual-queryable-records/ABC").then().statusCode(200).body(equalTo("code ABC"));
    }

    @Test
    void nestedRouteLoadsRecordsUsingTheScalarTeamId() {
        long id = ((Number) given().contentType(ContentType.JSON)
                .body("""
                        {"name":"related record","teamId":"42"}
                        """)
                .post("/api/queryable-records").then().statusCode(201)
                .extract().path("id")).longValue();
        try {
            given().get("/api/manual-queryable-records/42/developers").then().statusCode(200)
                    .body("$", hasSize(1)).body("[0].name", equalTo("related record"));
            given().get("/api/manual-queryable-records/43/developers").then().statusCode(200)
                    .body("$", hasSize(0));
        } finally {
            given().delete("/api/queryable-records/" + id);
        }
    }

    @Test
    void resourceSecurityAppliesToDefaultAndCustomRoutes() {
        for (String path : List.of("/api/secured-queryable-records", "/api/secured-queryable-records/count",
                "/api/secured-queryable-records/ping")) {
            given().get(path).then().statusCode(401);
            given().auth().preemptive().basic("alice", "secret").get(path).then().statusCode(200);
        }
        given().auth().preemptive().basic("alice", "secret")
                .get("/api/secured-queryable-records/1").then().statusCode(403);
    }

    private long createRecord(String name, String membership) {
        return ((Number) given().contentType(ContentType.JSON)
                .body("""
                        {"name":"%s","memberships":["%s"]}
                        """.formatted(name, membership))
                .post("/api/queryable-records").then().statusCode(201)
                .extract().path("id")).longValue();
    }

    private long createRecordWithTeam(String name, String team) {
        return ((Number) given().contentType(ContentType.JSON)
                .body("{\"name\":\"" + name + "\",\"teamId\":\"" + team + "\"}")
                .post("/api/queryable-records").then().statusCode(201)
                .extract().path("id")).longValue();
    }
}
