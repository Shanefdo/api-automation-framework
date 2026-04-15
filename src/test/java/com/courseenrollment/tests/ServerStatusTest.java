package com.courseenrollment.tests;

import com.courseenrollment.config.ApiConfig;
import io.qameta.allure.*;
import org.junit.jupiter.api.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for GET /status – server health check.
 * This test class runs first (alphabetically "A…") to confirm the server
 * is up before any other tests execute.
 */
@Epic("Course Enrollment API")
@Feature("Server Health")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("A - Server Status Tests")
class ServerStatusTest extends BaseTest {

    @Test
    @Order(1)
    @Story("Health Check")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("GET /status returns 200 and confirms server is running")
    void serverHealthCheck_returns200() {
        log.info("Checking server health at {}{}", ApiConfig.BASE_URL, ApiConfig.STATUS_ENDPOINT);

        var response = given()
                .when()
                .get(ApiConfig.STATUS_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract()
                .response();

        // Assert response is not empty and contains some indication of health
        assertThat(response.body().asString())
                .as("Status response body should not be empty")
                .isNotBlank();

        log.info("Server health check passed. Response: {}", response.body().asString());
    }

    @Test
    @Order(2)
    @Story("Health Check")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /status responds within acceptable time")
    void serverHealthCheck_responseTimeAcceptable() {
        var response = given()
                .when()
                .get(ApiConfig.STATUS_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract()
                .response();

        // Subsequent requests should be responsive (under 10 seconds)
        long responseTime = response.timeIn(java.util.concurrent.TimeUnit.MILLISECONDS);
        assertThat(responseTime)
                .as("Response time should be under 10 000 ms for a health check")
                .isLessThan(10_000L);

        log.info("Response time: {} ms", responseTime);
    }
}
