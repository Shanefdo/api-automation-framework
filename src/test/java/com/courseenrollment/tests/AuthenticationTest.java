package com.courseenrollment.tests;

import com.courseenrollment.config.ApiConfig;
import com.courseenrollment.utils.TokenManager;
import io.qameta.allure.*;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for instructor and student authentication.
 * Tokens are stored in TokenManager for use by all subsequent test classes.
 * This class is named "B…" so it runs immediately after the status check.
 */
@Epic("Course Enrollment API")
@Feature("Authentication")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("B - Authentication Tests")
class AuthenticationTest extends BaseTest {

    // ── Instructor Login ───────────────────────────────────────────────────────

    @Test
    @Order(1)
    @Story("Instructor Login")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("POST /instructors/login - valid credentials return token")
    void instructorLogin_validCredentials_returnsToken() {
        log.info("Logging in as instructor: {}", ApiConfig.INSTRUCTOR_USERNAME);

        var credentials = Map.of(
                "username", ApiConfig.INSTRUCTOR_USERNAME,
                "password", ApiConfig.INSTRUCTOR_PASSWORD
        );

        var response = given()
                .contentType(ContentType.JSON)
                .body(credentials)
                .log().all()
                .when()
                .post(ApiConfig.INSTRUCTOR_LOGIN_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract()
                .response();

        // Extract token – common field names used by APIs
        String token = extractToken(response.body().asString(), response.jsonPath());

        assertThat(token)
                .as("Instructor token should not be null or blank")
                .isNotBlank();

        TokenManager.setInstructorToken(token);
        log.info("Instructor token stored successfully (length: {})", token.length());
    }

    @Test
    @Order(2)
    @Story("Instructor Login")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /instructors/login - invalid password returns 401")
    void instructorLogin_invalidPassword_returns401() {
        var credentials = Map.of(
                "username", ApiConfig.INSTRUCTOR_USERNAME,
                "password", ApiConfig.INVALID_PASSWORD
        );

        given()
                .body(credentials)
                .when()
                .post(ApiConfig.INSTRUCTOR_LOGIN_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_UNAUTHORIZED);

        log.info("Negative auth test passed — wrong password correctly rejected");
    }

    // ── Student Login ──────────────────────────────────────────────────────────

    @Test
    @Order(3)
    @Story("Student Login")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("POST /students/login - valid credentials return token")
    void studentLogin_validCredentials_returnsToken() {
        log.info("Logging in as student: {}", ApiConfig.STUDENT_USERNAME);

        var credentials = Map.of(
                "username", ApiConfig.STUDENT_USERNAME,
                "password", ApiConfig.STUDENT_PASSWORD
        );

        var response = given()
                .body(credentials)
                .when()
                .post(ApiConfig.STUDENT_LOGIN_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract()
                .response();

        String token = extractToken(response.body().asString(), response.jsonPath());

        assertThat(token)
                .as("Student token should not be null or blank")
                .isNotBlank();

        TokenManager.setStudentToken(token);
        log.info("Student token stored successfully (length: {})", token.length());
    }

    @Test
    @Order(4)
    @Story("Student Login")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /students/login - invalid password returns 401")
    void studentLogin_invalidPassword_returns401() {
        var credentials = Map.of(
                "username", ApiConfig.STUDENT_USERNAME,
                "password", ApiConfig.INVALID_PASSWORD
        );

        given()
                .body(credentials)
                .when()
                .post(ApiConfig.STUDENT_LOGIN_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_UNAUTHORIZED);
    }

    @Test
    @Order(5)
    @Story("Token Validity")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Each login provides a new token")
    void eachLogin_providesNewToken() {
        var credentials = Map.of(
                "username", ApiConfig.STUDENT_USERNAME,
                "password", ApiConfig.STUDENT_PASSWORD
        );

        // First login
        var response1 = given()
                .body(credentials)
                .when()
                .post(ApiConfig.STUDENT_LOGIN_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract().response();

        pause(1000); // slight pause to ensure token differs

        // Second login
        var response2 = given()
                .body(credentials)
                .when()
                .post(ApiConfig.STUDENT_LOGIN_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract().response();

        String token1 = extractToken(response1.body().asString(), response1.jsonPath());
        String token2 = extractToken(response2.body().asString(), response2.jsonPath());

        assertThat(token1).as("Token 1 should not be blank").isNotBlank();
        assertThat(token2).as("Token 2 should not be blank").isNotBlank();

        // Tokens should be unique per login per the business requirement
        assertThat(token1)
                .as("A new token must be provided on each login")
                .isNotEqualTo(token2);

        log.info("Confirmed: each login provides a distinct token");

        // Refresh the stored student token with the latest
        TokenManager.setStudentToken(token2);
    }

    // ── Helper ─────────────────────────────────────────────────────────────────

    /**
     * Attempts to extract a token from several common JSON field names.
     */
    private String extractToken(String body, io.restassured.path.json.JsonPath jp) {
        for (String field : new String[]{"token", "accessToken", "access_token", "authToken", "jwt"}) {
            try {
                String val = jp.getString(field);
                if (val != null && !val.isBlank()) return val;
            } catch (Exception ignored) {
            }
        }
        // Fallback: if the response body itself looks like a raw token string
        if (body != null && !body.isBlank() && !body.trim().startsWith("{")) {
            return body.trim().replace("\"", "");
        }
        throw new AssertionError("Could not extract token from response: " + body);
    }
}
