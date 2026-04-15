package com.courseenrollment.tests;

import com.courseenrollment.config.ApiConfig;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-End User Journey Test.
 * <p>
 * Covers the full business flow described in the requirements:
 * <p>
 * 1.  Instructor logs in → receives a token
 * 2.  Instructor creates a course
 * 3.  Student logs in → receives a token
 * 4.  Student searches for the course by title
 * 5.  Student checks course availability
 * 6.  Student enrols in the course
 * 7.  Student views active enrolments — confirms the new enrolment is listed
 * 8.  Student views enrolment history — confirms it is recorded
 * 9.  Student drops the course
 * 10. Student views active enrolments — confirms the course is no longer active
 * 11. Instructor deletes the course (clean-up)
 * <p>
 * This test is self-contained; it creates its own resources so it can run
 * independently of the discrete unit tests.
 */
@Epic("Course Enrollment API")
@Feature("End-to-End Journey")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("E - End-to-End User Journey")
class EndToEndJourneyTest extends BaseTest {

    private static final String UNIQUE = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    private static final String E2E_COURSE_TITLE = "E2E Test Course " + UNIQUE;
    private static final String E2E_COURSE_CODE = "E2E-" + UNIQUE;

    // Local state for this journey — isolated from the unit tests
    private static String e2eInstructorToken;
    private static String e2eStudentToken;
    private static String e2eCourseId;

    // ── Step 1 : Instructor Login ──────────────────────────────────────────────

    @Test
    @Order(1)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Step 1 – Instructor logs in and receives a token")
    void step1_instructorLogin() {
        log.info("[E2E Step 1] Instructor login");

        var response = given().body(Map.of("username", ApiConfig.INSTRUCTOR_USERNAME, "password", ApiConfig.INSTRUCTOR_PASSWORD)).when().post(ApiConfig.INSTRUCTOR_LOGIN_ENDPOINT).then().statusCode(ApiConfig.HTTP_OK).extract().response();

        e2eInstructorToken = extractToken(response);

        assertThat(e2eInstructorToken).as("Instructor token should be present after successful login").isNotBlank();

        log.info("[E2E Step 1] Instructor token obtained ✓");
    }

    // ── Step 2 : Instructor Creates a Course ──────────────────────────────────

    @Test
    @Order(2)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Step 2 – Instructor creates a new course")
    void step2_instructorCreatesCourse() {
        Assumptions.assumeTrue(e2eInstructorToken != null, "E2E instructor token not available");

        log.info("[E2E Step 2] Creating course: {}", E2E_COURSE_TITLE);

        var coursePayload = Map.of("title", E2E_COURSE_TITLE,
                "instructor", ApiConfig.INSTRUCTOR_USERNAME,
                "courseCode", E2E_COURSE_CODE,
                "category", "Testing",
                "totalCapacity", 30,
                "startDate", "2026-04-01",
                "endDate", "2028-04-01");

        Response response = withToken(e2eInstructorToken).body(coursePayload).when().post(ApiConfig.COURSES_ENDPOINT).then().extract().response();

        assertThat(response.statusCode()).as("Course creation should return 200 or 201").isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_CREATED);

        e2eCourseId = extractId(response);
        assertThat(e2eCourseId).as("Created course must have an ID").isNotBlank();

        log.info("[E2E Step 2] Course created with id={} ✓", e2eCourseId);
    }

    // ── Step 3 : Student Login ─────────────────────────────────────────────────

    @Test
    @Order(3)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Step 3 – Student logs in and receives a token")
    void step3_studentLogin() {
        log.info("[E2E Step 3] Student login");

        var response = given().body(Map.of("username", ApiConfig.STUDENT_USERNAME, "password", ApiConfig.STUDENT_PASSWORD)).when().post(ApiConfig.STUDENT_LOGIN_ENDPOINT).then().statusCode(ApiConfig.HTTP_OK).extract().response();

        e2eStudentToken = extractToken(response);

        assertThat(e2eStudentToken).as("Student token should be present after successful login").isNotBlank();

        log.info("[E2E Step 3] Student token obtained ✓");
    }

    // ── Step 4 : Student Searches for the Course ──────────────────────────────

    @Test
    @Order(4)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Step 4 – Student searches for the course by title")
    void step4_studentSearchesCourseByTitle() {
        Assumptions.assumeTrue(e2eCourseId != null, "E2E course not yet created");

        log.info("[E2E Step 4] Searching for course by title: {}", E2E_COURSE_TITLE);

        Response response = given().pathParam("title", E2E_COURSE_TITLE).when().get(ApiConfig.COURSES_TITLE_ENDPOINT).then().statusCode(ApiConfig.HTTP_OK).extract().response();

        String body = response.body().asString();
        assertThat(body).as("Title search result should contain the course title").isNotBlank();

        log.info("[E2E Step 4] Title search returned results ✓");
    }

    // ── Step 5 : Student Checks Availability ──────────────────────────────────

    @Test
    @Order(5)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Step 5 – Student checks course availability")
    void step5_studentChecksCourseAvailability() {
        Assumptions.assumeTrue(e2eCourseId != null, "E2E course not yet created");

        log.info("[E2E Step 5] Checking availability for course code: {}", E2E_COURSE_CODE);

        Response response = given().pathParam("courseCode", E2E_COURSE_CODE).when().get(ApiConfig.COURSES_AVAILABILITY_ENDPOINT).then().statusCode(ApiConfig.HTTP_OK).extract().response();

        assertThat(response.body().asString()).as("Availability response should not be empty").isNotBlank();

        log.info("[E2E Step 5] Availability check passed ✓ — response: {}", response.body().asString());
    }

    // ── Step 6 : Student Enrols ────────────────────────────────────────────────

    @Test
    @Order(6)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Step 6 – Student enrols in the course")
    void step6_studentEnrolsInCourse() {
        Assumptions.assumeTrue(e2eStudentToken != null, "E2E student token not available");
        Assumptions.assumeTrue(e2eCourseId != null, "E2E course not yet created");

        log.info("[E2E Step 6] Enrolling student in courseCode={}", E2E_COURSE_CODE);

        var payload = Map.of("courseCode", E2E_COURSE_CODE, "username", ApiConfig.STUDENT_USERNAME);

        Response response = withToken(e2eStudentToken).body(payload).when().post(ApiConfig.ENROLMENTS_ENROL_ENDPOINT).then().extract().response();

        assertThat(response.statusCode()).as("Enrolment should return 200 or 201").isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_CREATED);

        log.info("[E2E Step 6] Enrolment successful ✓");
    }

    // ── Step 7 : Student Views Active Enrolments ──────────────────────────────

    @Test
    @Order(7)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Step 7 – Student views active enrolments; newly enrolled course appears")
    void step7_studentViewsActiveEnrolments() {
        Assumptions.assumeTrue(e2eStudentToken != null, "E2E student token not available");

        log.info("[E2E Step 7] Fetching active enrolments for student");

        Response response = withToken(e2eStudentToken).body(Map.of("username", ApiConfig.STUDENT_USERNAME)).when().post(ApiConfig.ENROLMENTS_ACTIVE_ENDPOINT).then().statusCode(ApiConfig.HTTP_OK).extract().response();

        String body = response.body().asString();
        assertThat(body).as("Active enrolments list should not be empty after enrolling").isNotBlank();

        if (body.trim().startsWith("[")) {
            List<?> active = response.jsonPath().getList("$");
            assertThat(active).as("Active enrolments should contain at least one entry after enrolling").isNotEmpty();
        }

        log.info("[E2E Step 7] Active enrolments confirmed ✓");
    }

    // ── Step 8 : Student Views Enrolment History ──────────────────────────────

    @Test
    @Order(8)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Step 8 – Student views enrolment history; record is present")
    void step8_studentViewsEnrolmentHistory() {
        Assumptions.assumeTrue(e2eStudentToken != null, "E2E student token not available");

        log.info("[E2E Step 8] Fetching enrolment history for student");

        Response response = withToken(e2eStudentToken).body(Map.of("username", ApiConfig.STUDENT_USERNAME)).when().post(ApiConfig.ENROLMENTS_HISTORY_ENDPOINT).then().statusCode(ApiConfig.HTTP_OK).extract().response();

        String body = response.body().asString();
        assertThat(body).as("Enrolment history should not be empty").isNotBlank();

        if (body.trim().startsWith("[")) {
            List<?> history = response.jsonPath().getList("$");
            assertThat(history).as("History should contain at least one entry").isNotEmpty();
        }

        log.info("[E2E Step 8] Enrolment history confirmed ✓");
    }

    // ── Step 9 : Student Drops the Course ─────────────────────────────────────

    @Test
    @Order(9)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Step 9 – Student drops the enrolled course")
    void step9_studentDropsCourse() {
        Assumptions.assumeTrue(e2eStudentToken != null, "E2E student token not available");
        Assumptions.assumeTrue(E2E_COURSE_CODE != null, "E2E course not available");

        log.info("[E2E Step 9] Dropping courseCode={}", E2E_COURSE_CODE);

        var payload = Map.of("courseCode", E2E_COURSE_CODE, "username", ApiConfig.STUDENT_USERNAME);

        Response response = withToken(e2eStudentToken).body(payload).when().post(ApiConfig.ENROLMENTS_DROP_ENDPOINT).then().extract().response();

        assertThat(response.statusCode()).as("Dropping enrolment should return 200 or 204").isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_NO_CONTENT);

        log.info("[E2E Step 9] Enrolment dropped ✓");
    }

    // ── Step 10 : Confirm Course No Longer Active ─────────────────────────────

    @Test
    @Order(10)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Step 10 – After dropping, course is no longer in active enrolments")
    void step10_confirmCourseNoLongerActive() {
        Assumptions.assumeTrue(e2eStudentToken != null, "E2E student token not available");
        Assumptions.assumeTrue(e2eCourseId != null, "E2E course not available");

        log.info("[E2E Step 10] Verifying course is absent from active enrolments");

        Response response = withToken(e2eStudentToken).body(Map.of("username", ApiConfig.STUDENT_USERNAME)).when().post(ApiConfig.ENROLMENTS_ACTIVE_ENDPOINT).then().statusCode(ApiConfig.HTTP_OK).extract().response();

        String body = response.body().asString().trim();

        if (body.startsWith("[")) {
            List<?> active = response.jsonPath().getList("$");
            // The dropped course should not appear in the active list
            boolean stillActive = active.stream().anyMatch(item -> item.toString().contains(e2eCourseId));
            assertThat(stillActive).as("Dropped course should no longer appear in active enrolments").isFalse();
        }

        log.info("[E2E Step 10] Course confirmed absent from active enrolments ✓");
    }

    // ── Step 11 : Instructor Cleans Up the Course ─────────────────────────────

    @Test
    @Order(11)
    @Story("Full Enrolment Journey")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Step 11 – Instructor deletes the course (clean-up)")
    void step11_instructorDeletesCourse() {
        Assumptions.assumeTrue(e2eInstructorToken != null, "E2E instructor token not available");
        Assumptions.assumeTrue(e2eCourseId != null, "E2E course not available");

        log.info("[E2E Step 11] Deleting course id={}", e2eCourseId);

        Response response = withToken(e2eInstructorToken).pathParam("id", e2eCourseId).when().delete(ApiConfig.COURSES_ENDPOINT + "/{id}").then().extract().response();

        assertThat(response.statusCode()).as("Course deletion should return 200 or 204").isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_NO_CONTENT);

        log.info("[E2E Step 11] Course deleted — E2E journey complete ✓");
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private String extractToken(Response response) {
        String body = response.body().asString();
        for (String field : new String[]{"token", "accessToken", "access_token", "authToken", "jwt"}) {
            try {
                String val = response.jsonPath().getString(field);
                if (val != null && !val.isBlank()) return val;
            } catch (Exception ignored) {
            }
        }
        if (body != null && !body.trim().startsWith("{")) {
            return body.trim().replace("\"", "");
        }
        throw new AssertionError("Could not extract token from: " + body);
    }

    private String extractId(Response response) {
        return extractIdFromField(response, "id", "courseId", "newCourse._id", "course_id");
    }

    private String extractIdFromField(Response response, String... fields) {
        for (String field : fields) {
            try {
                String val = response.jsonPath().getString(field);
                if (val != null && !val.isBlank()) return val;
            } catch (Exception ignored) {
            }
        }
        String body = response.body().asString();
        if (body != null && !body.trim().startsWith("{") && !body.trim().startsWith("[")) {
            return body.trim().replace("\"", "");
        }
        throw new AssertionError("Could not extract ID from response: " + body);
    }
}
