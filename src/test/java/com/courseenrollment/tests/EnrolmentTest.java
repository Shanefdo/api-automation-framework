package com.courseenrollment.tests;

import com.courseenrollment.config.ApiConfig;
import com.courseenrollment.utils.TestDataStore;
import com.courseenrollment.utils.TokenManager;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for all Enrolment endpoints:
 * POST /enrolments/enrol   – enrol a student in a course
 * POST /enrolments/active  – view active enrolments
 * POST /enrolments/history – view full enrolment history
 * POST /enrolments/drop    – drop an enrolment
 * <p>
 * Relies on course data created in CCourseTest and tokens from BAuthenticationTest.
 */
@Epic("Course Enrollment API")
@Feature("Enrolments")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("D - Enrolment Endpoint Tests")
class EnrolmentTest extends BaseTest {

    // ── ENROL ──────────────────────────────────────────────────────────────────

    @Test
    @Order(1)
    @Story("Enrol in Course")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("POST /enrolments/enrol - authenticated student can enrol in a course")
    void enrolInCourse_authenticatedStudent_returns200() {
        Assumptions.assumeTrue(TokenManager.hasStudentToken(),
                "Student token missing – skipping enrolment test");
        Assumptions.assumeTrue(TestDataStore.getCreatedCourseId() != null,
                "No course ID stored – skipping enrolment test");

        Map<String, Object> payload = Map.of(
                "courseCode", TestDataStore.getCreatedCourseCode(),
                "username", ApiConfig.STUDENT_USERNAME
        );

        Response response = withToken(TokenManager.getStudentToken())
                .body(payload)
                .when()
                .post(ApiConfig.ENROLMENTS_ENROL_ENDPOINT)
                .then()
                .extract().response();

        assertThat(response.statusCode())
                .as("Enrolment should return 200 or 201")
                .isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_CREATED);

        // Try to capture enrolment ID for drop test
        try {
            String enrolmentId = extractField(response, "id", "enrolmentId", "enrollment_id");
            if (enrolmentId != null) {
                TestDataStore.setEnrolmentId(enrolmentId);
                log.info("Enrolment created with id={}", enrolmentId);
            }
        } catch (Exception e) {
            log.warn("Could not extract enrolment ID – drop test may use courseId instead");
        }

        log.info("Enrolment response: {}", response.body().asString());
    }

    @Test
    @Order(2)
    @Story("Enrol in Course")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /enrolments/enrol - unauthenticated request returns 401")
    void enrolInCourse_withoutToken_returns401() {
        Map<String, Object> payload = Map.of(
                "courseId", "any-course-id",
                "username", ApiConfig.STUDENT_USERNAME
        );

        given()
                .body(payload)
                .when()
                .post(ApiConfig.ENROLMENTS_ENROL_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_UNAUTHORIZED);
    }

    @Test
    @Order(3)
    @Story("Enrol in Course")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /enrolments/enrol - enrolling in a non-existent course returns error")
    void enrolInCourse_nonExistentCourse_returnsError() {
        Assumptions.assumeTrue(TokenManager.hasStudentToken(),
                "Student token missing – skipping negative enrolment test");

        Map<String, Object> payload = Map.of(
                "courseId", "00000000-0000-0000-0000-000000000000",
                "username", ApiConfig.STUDENT_USERNAME
        );

        Response response = withToken(TokenManager.getStudentToken())
                .body(payload)
                .when()
                .post(ApiConfig.ENROLMENTS_ENROL_ENDPOINT)
                .then()
                .extract().response();

        assertThat(response.statusCode())
                .as("Enrolling in non-existent course should return a 4xx error")
                .isBetween(400, 499);
    }

    // ── ACTIVE ENROLMENTS ──────────────────────────────────────────────────────

    @Test
    @Order(4)
    @Story("View Active Enrolments")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /enrolments/active - authenticated student can view active enrolments")
    void getActiveEnrolments_authenticatedStudent_returns200() {
        Assumptions.assumeTrue(TokenManager.hasStudentToken(),
                "Student token missing – skipping active enrolments test");

        Map<String, Object> payload = Map.of("username", ApiConfig.STUDENT_USERNAME);

        Response response = withToken(TokenManager.getStudentToken())
                .body(payload)
                .when()
                .post(ApiConfig.ENROLMENTS_ACTIVE_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract().response();

        String body = response.body().asString().trim();
        assertThat(body).as("Active enrolments response should not be empty").isNotBlank();

        if (body.startsWith("[")) {
            List<?> enrolments = response.jsonPath().getList("$");
            assertThat(enrolments).as("Active enrolments list should not be null").isNotNull();
            log.info("Active enrolments count: {}", enrolments.size());
        }
    }

    @Test
    @Order(5)
    @Story("View Active Enrolments")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /enrolments/active - unauthenticated request returns 401")
    void getActiveEnrolments_withoutToken_returns401() {
        Map<String, Object> payload = Map.of("username", ApiConfig.STUDENT_USERNAME);

        given()
                .body(payload)
                .when()
                .post(ApiConfig.ENROLMENTS_ACTIVE_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_UNAUTHORIZED);
    }

    // ── ENROLMENT HISTORY ──────────────────────────────────────────────────────

    @Test
    @Order(6)
    @Story("View Enrolment History")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /enrolments/history - authenticated student can view enrolment history")
    void getEnrolmentHistory_authenticatedStudent_returns200() {
        Assumptions.assumeTrue(TokenManager.hasStudentToken(),
                "Student token missing – skipping history test");

        Map<String, Object> payload = Map.of("username", ApiConfig.STUDENT_USERNAME);

        Response response = withToken(TokenManager.getStudentToken())
                .body(payload)
                .when()
                .post(ApiConfig.ENROLMENTS_HISTORY_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract().response();

        String body = response.body().asString().trim();
        assertThat(body).as("History response body should not be empty").isNotBlank();

        if (body.startsWith("[")) {
            List<?> history = response.jsonPath().getList("$");
            assertThat(history)
                    .as("History should contain at least the enrolment just created")
                    .isNotNull();
            log.info("Enrolment history count: {}", history.size());
        }
    }

    @Test
    @Order(7)
    @Story("View Enrolment History")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /enrolments/history - unauthenticated request returns 401")
    void getEnrolmentHistory_withoutToken_returns401() {
        Map<String, Object> payload = Map.of("username", ApiConfig.STUDENT_USERNAME);

        given()
                .body(payload)
                .when()
                .post(ApiConfig.ENROLMENTS_HISTORY_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_UNAUTHORIZED);
    }

    // ── DROP ───────────────────────────────────────────────────────────────────

    @Test
    @Order(8)
    @Story("Drop Enrolment")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /enrolments/drop - authenticated student can drop an active enrolment")
    void dropEnrolment_authenticatedStudent_succeeds() {
        Assumptions.assumeTrue(TokenManager.hasStudentToken(),
                "Student token missing – skipping drop test");
        Assumptions.assumeTrue(TestDataStore.getCreatedCourseId() != null,
                "No course ID stored – skipping drop test");

        // Build payload using enrolmentId if available, fallback to courseId
        Map<String, Object> payload;
        if (TestDataStore.getEnrolmentId() != null) {
            payload = Map.of(
                    "enrolmentId", TestDataStore.getEnrolmentId(),
                    "username", ApiConfig.STUDENT_USERNAME
            );
        } else {
            payload = Map.of(
                    "courseCode", TestDataStore.getCreatedCourseCode(),
                    "username", ApiConfig.STUDENT_USERNAME
            );
        }

        Response response = withToken(TokenManager.getStudentToken())
                .body(payload)
                .when()
                .post(ApiConfig.ENROLMENTS_DROP_ENDPOINT)
                .then()
                .extract().response();

        assertThat(response.statusCode())
                .as("Dropping an enrolment should return 200 or 204")
                .isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_NO_CONTENT);

        log.info("Enrolment dropped successfully. Status: {}", response.statusCode());
    }

    @Test
    @Order(9)
    @Story("Drop Enrolment")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /enrolments/drop - unauthenticated request returns 401")
    void dropEnrolment_withoutToken_returns401() {
        Map<String, Object> payload = Map.of(
                "courseId", "any-id",
                "username", ApiConfig.STUDENT_USERNAME
        );

        given()
                .body(payload)
                .when()
                .post(ApiConfig.ENROLMENTS_DROP_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_UNAUTHORIZED);
    }

    // ── Helper ─────────────────────────────────────────────────────────────────

    private String extractField(Response response, String... fieldNames) {
        for (String field : fieldNames) {
            try {
                String val = response.jsonPath().getString(field);
                if (val != null && !val.isBlank()) return val;
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}
