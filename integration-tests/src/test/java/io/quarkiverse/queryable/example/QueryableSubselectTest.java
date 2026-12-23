package io.quarkiverse.queryable.example;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class QueryableSubselectTest {

    @Test
    void filtersAndReadsHibernateSubselectEntities() {
        given()
                .get("/api/journal-balances")
                .then()
                .statusCode(200)
                .header("listSize", "2")
                .body("$", hasSize(2))
                .body("[0].name", equalTo("Bank"))
                .body("[0].balance", equalTo(100.00f))
                .body("[1].name", equalTo("Cash"))
                .body("[1].balance", equalTo(15.50f));

        given()
                .queryParam("like.name", "cas")
                .get("/api/journal-balances")
                .then()
                .statusCode(200)
                .header("listSize", "1")
                .body("$", hasSize(1))
                .body("[0].journalId", equalTo(1))
                .body("[0].name", equalTo("Cash"));

        given()
                .queryParam("efrom.balance", "20")
                .get("/api/journal-balances")
                .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].name", equalTo("Bank"));

        given()
                .queryParam("in.journalId", "1,3")
                .get("/api/journal-balances")
                .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].name", equalTo("Cash"));

        given()
                .queryParam("fields", "name,balance")
                .queryParam("orderBy", "balance desc")
                .get("/api/journal-balances")
                .then()
                .statusCode(200)
                .body("$", hasSize(2))
                .body("[0].name", equalTo("Bank"))
                .body("[0].balance", equalTo(100.00f))
                .body("[0].journalId", equalTo(null));

        given()
                .get("/api/journal-balances/1")
                .then()
                .statusCode(200)
                .body("name", equalTo("Cash"))
                .body("balance", equalTo(15.50f));

        given()
                .get("/api/journal-balances/3")
                .then()
                .statusCode(404);

        given()
                .get("/api/journal-balances/count")
                .then()
                .statusCode(200)
                .body(equalTo("2"));
    }

    @Test
    void rejectsWritesOnImmutableSubselectEntities() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"journalId":4,"name":"Payroll","balance":1}
                        """)
                .post("/api/journal-balances")
                .then()
                .statusCode(405);

        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"journalId":1,"name":"Cash","balance":1}
                        """)
                .put("/api/journal-balances/1")
                .then()
                .statusCode(405);

        given()
                .delete("/api/journal-balances/1")
                .then()
                .statusCode(405);
    }
}
