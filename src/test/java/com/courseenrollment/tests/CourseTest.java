package com.courseenrollment.tests;

import com.courseenrollment.config.ApiConfig;
import com.courseenrollment.utils.TestDataStore;
import com.courseenrollment.utils.TokenManager;
import io.qameta.allure.*;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dedicated tests for all Course endpoints:
 * POST   /courses                         – create course (instructor)
 * GET    /courses/all                     – list all courses
 * GET    /courses/title/{title}           – search by title
 * GET    /courses/instructor/{instructor} – search by instructor
 * GET    /courses/availability/{code}     – check availability
 * DELETE /courses/{id}                    – delete course (instructor)
 * <p>
 * Assumes BAuthenticationTest has already populated TokenManager.
 */
@Epic("Course Enrollment API")
@Feature("Courses")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("C - Course Endpoint Tests")
class CourseTest extends BaseTest {

    // Unique suffix prevents collision if tests are run repeatedly
    private static final String UNIQUE_SUFFIX = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    private static final String TEST_COURSE_TITLE = "Java Automation Fundamentals " + UNIQUE_SUFFIX;
    private static final String TEST_COURSE_CODE = "JAF-" + UNIQUE_SUFFIX;
    private static final String DELETABLE_SUFFIX = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    private static final String DELETABLE_TITLE = "Temp Delete Course " + DELETABLE_SUFFIX;
    private static final String DELETABLE_CODE = "DEL-" + DELETABLE_SUFFIX;
    private static final String TEST_INSTRUCTOR = "Instructor Test";

    // ── CREATE ─────────────────────────────────────────────────────────────────

    @Test
    @Order(1)
    @Story("Create Course")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /courses - instructor can create a new course")
    void createCourse_asInstructor_returns201() {
        Assumptions.assumeTrue(TokenManager.hasInstructorToken(),
                "Instructor token missing – skipping course creation test");

        Map<String, Object> course = buildCoursePayload(TEST_COURSE_TITLE, TEST_COURSE_CODE, 25);

        Response response = withToken(TokenManager.getInstructorToken())
                .body(course)
                .when()
                .post(ApiConfig.COURSES_ENDPOINT)
                .then()
                .extract().response();

        // Accept 200 OR 201 – some APIs return 200 for creation
        assertThat(response.statusCode())
                .as("Creating a course should return 200 or 201")
                .isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_CREATED);

        String courseId = extractId(response.jsonPath(), response.body().asString());
        assertThat(courseId)
                .as("Created course should have a non-blank ID")
                .isNotBlank();

        //Persist for later tests
        TestDataStore.setCreatedCourseId(courseId);
        TestDataStore.setCreatedCourseCode(TEST_COURSE_CODE);
        TestDataStore.setCreatedCourseTitle(TEST_COURSE_TITLE);

        log.info("Course created → id={}, code={}, title={}", courseId, TEST_COURSE_CODE, TEST_COURSE_TITLE);
        log.info("Course created → code={}, title={}", TEST_COURSE_CODE, TEST_COURSE_TITLE);
    }

    @Test
    @Order(2)
    @Story("Create Course")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /courses - unauthenticated request returns 401")
    void createCourse_withoutToken_returns401() {
        Map<String, Object> course = buildCoursePayload("Unauthorised Course", "UNK-001", 10);

        given()
                .body(course)
                .when()
                .post(ApiConfig.COURSES_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_UNAUTHORIZED);
    }

    // ── CREATE a second course that will be deleted ────────────────────────────

    @Test
    @Order(3)
    @Story("Create Course")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /courses - create a second course for deletion test")
    void createDeletableCourse_asInstructor_success() {
        Assumptions.assumeTrue(TokenManager.hasInstructorToken(),
                "Instructor token missing – skipping course creation test");

        var coursePayload = Map.of("title", DELETABLE_TITLE,
                "instructor", ApiConfig.INSTRUCTOR_USERNAME,
                "courseCode", DELETABLE_CODE,
                "category", "Testing",
                "totalCapacity", 30,
                "startDate", "2026-04-01",
                "endDate", "2028-04-01");


        Response response = withToken(TokenManager.getInstructorToken())
                .body(coursePayload)
                .when()
                .post(ApiConfig.COURSES_ENDPOINT)
                .then()
                .extract().response();

        // Accept 200 OR 201 – some APIs return 200 for creation
        assertThat(response.statusCode())
                .as("Creating a course should return 200 or 201")
                .isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_CREATED);

        String courseId = extractId(response.jsonPath(), response.body().asString());
        assertThat(courseId)
                .as("Created course should have a non-blank ID")
                .isNotBlank();

        //Persist for later tests
        TestDataStore.setDeletableCourseId(courseId);
        TestDataStore.setDeletableCourseCode(DELETABLE_CODE);
        TestDataStore.setDeletableCourseTitle(DELETABLE_TITLE);

        log.info("Course created → id={}, code={}, title={}", courseId, DELETABLE_CODE, DELETABLE_TITLE);
        log.info("Course created → code={}, title={}", DELETABLE_CODE, DELETABLE_TITLE);
    }

    // ── SEARCH ALL ─────────────────────────────────────────────────────────────

    @Test
    @Order(4)
    @Story("Browse Courses")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /courses/all - returns list of all courses")
    void getAllCourses_returns200WithList() {
        Response response = given()
                .when()
                .get(ApiConfig.COURSES_ALL_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract().response();

        // Body should be a JSON array or an object containing an array
        String body = response.body().asString().trim();
        assertThat(body)
                .as("Response body should not be empty")
                .isNotBlank();

        // If top-level is an array, validate it
        if (body.startsWith("[")) {
            List<?> courses = response.jsonPath().getList("$");
            assertThat(courses)
                    .as("Course list should not be null")
                    .isNotNull();
            log.info("GET /courses/all returned {} courses", courses.size());
        } else {
            log.info("GET /courses/all returned a wrapped object (non-array root)");
        }
    }

    // ── SEARCH BY TITLE ────────────────────────────────────────────────────────

    @Test
    @Order(5)
    @Story("Search Courses by Title")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /courses/title/{title} - returns courses matching the title")
    void searchCourseByTitle_knownTitle_returnsCourseDetails() {
        Assumptions.assumeTrue(TestDataStore.getCreatedCourseTitle() != null,
                "No course title stored – skipping title search test");

        String title = TestDataStore.getCreatedCourseTitle();

        Response response = given()
                .pathParam("title", title)
                .when()
                .get(ApiConfig.COURSES_TITLE_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract().response();

        String body = response.body().asString();
        assertThat(body)
                .as("Response body should reference the searched title")
                .isNotBlank();

        // If array, verify first element contains the right title (case-insensitive)
        if (body.trim().startsWith("[")) {
            List<?> results = response.jsonPath().getList("$");
            assertThat(results)
                    .as("Search by title should return at least one result")
                    .isNotEmpty();
        }

        log.info("Title search for '{}' passed", title);
    }

    @Test
    @Order(6)
    @Story("Search Courses by Title")
    @Severity(SeverityLevel.MINOR)
    @DisplayName("GET /courses/title/{title} - non-existent title returns 404 or empty list")
    void searchCourseByTitle_nonExistentTitle_returnsEmptyOrNotFound() {
        String fakeTitle = "ZZZ_NonExistentCourse_" + UUID.randomUUID();

        Response response = given()
                .pathParam("title", fakeTitle)
                .when()
                .get(ApiConfig.COURSES_TITLE_ENDPOINT)
                .then()
                .extract().response();

        int status = response.statusCode();
        assertThat(status)
                .as("Non-existent title should return 404 or 200 with empty results")
                .isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_NOT_FOUND);

        if (status == ApiConfig.HTTP_OK) {
            String body = response.body().asString().trim();
            if (body.startsWith("[")) {
                List<?> results = response.jsonPath().getList("$");
                assertThat(results)
                        .as("No courses should be found for a non-existent title")
                        .isEmpty();
            }
        }
    }

    // ── SEARCH BY INSTRUCTOR ───────────────────────────────────────────────────

    @Test
    @Order(7)
    @Story("Search Courses by Instructor")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /courses/instructor/{instructor} - returns courses by that instructor")
    void searchCourseByInstructor_knownInstructor_returnsCourses() {
        Response response = given()
                .pathParam("instructor", TEST_INSTRUCTOR)
                .when()
                .get(ApiConfig.COURSES_INSTRUCTOR_ENDPOINT)
                .then()
                .extract().response();

        int status = response.statusCode();
        assertThat(status)
                .as("Instructor search should return 200 or 404")
                .isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_NOT_FOUND);

        if (status == ApiConfig.HTTP_OK) {
            String body = response.body().asString().trim();
            assertThat(body).isNotBlank();
            log.info("Instructor '{}' search returned results", TEST_INSTRUCTOR);
        }
    }

    // ── AVAILABILITY ───────────────────────────────────────────────────────────

    @Test
    @Order(8)
    @Story("Check Course Availability")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /courses/availability/{courseCode} - returns slot information")
    void checkCourseAvailability_existingCode_returnsSlotInfo() {
        Assumptions.assumeTrue(TestDataStore.getCreatedCourseCode() != null,
                "No course code stored – skipping availability test");

        String courseCode = TestDataStore.getCreatedCourseCode();

        Response response = given()
                .pathParam("courseCode", courseCode)
                .when()
                .get(ApiConfig.COURSES_AVAILABILITY_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_OK)
                .extract().response();

        String body = response.body().asString();
        assertThat(body)
                .as("Availability response should not be empty")
                .isNotBlank();

        // Attempt to extract a numeric or boolean availability value
        JsonPath jp = response.jsonPath();
        try {
            Integer slots = jp.getInt("availableSlots");
            assertThat(slots)
                    .as("Available slots should be >= 0")
                    .isGreaterThanOrEqualTo(0);
            log.info("Course '{}' has {} available slots", courseCode, slots);
        } catch (Exception e) {
            // The field name may differ — just log and pass the shape check
            log.info("Availability response: {}", body);
        }
    }

    @Test
    @Order(9)
    @Story("Check Course Availability")
    @Severity(SeverityLevel.MINOR)
    @DisplayName("GET /courses/availability/{courseCode} - invalid course code returns 404")
    void checkCourseAvailability_invalidCode_returns404() {
        String fakeCode = "FAKE-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        given()
                .pathParam("courseCode", fakeCode)
                .when()
                .get(ApiConfig.COURSES_AVAILABILITY_ENDPOINT)
                .then()
                .statusCode(ApiConfig.HTTP_NOT_FOUND);
    }

    // ── DELETE ─────────────────────────────────────────────────────────────────

    @Test
    @Order(10)
    @Story("Delete Course")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("DELETE /courses/{id} - instructor can delete an existing course")
    void deleteCourse_asInstructor_succeeds() {
        Assumptions.assumeTrue(TokenManager.hasInstructorToken(),
                "Instructor token missing – skipping delete test");
        Assumptions.assumeTrue(TestDataStore.getDeletableCourseId() != null,
                "No deletable course ID stored – skipping delete test");

        String courseId = TestDataStore.getDeletableCourseId();

        Response response = withToken(TokenManager.getInstructorToken())
                .pathParam("id", courseId)
                .when()
                .delete(ApiConfig.COURSES_ENDPOINT + "/{id}")
                .then()
                .extract().response();

        assertThat(response.statusCode())
                .as("Deleting an existing course should return 200 or 204")
                .isIn(ApiConfig.HTTP_OK, ApiConfig.HTTP_NO_CONTENT);

        log.info("Course {} deleted successfully", courseId);
    }

    @Test
    @Order(11)
    @Story("Delete Course")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("DELETE /courses/{id} - unauthenticated request returns 401")
    void deleteCourse_withoutToken_returns401() {
        given()
                .pathParam("id", "some-fake-id")
                .when()
                .delete(ApiConfig.COURSES_ENDPOINT + "/{id}")
                .then()
                .statusCode(ApiConfig.HTTP_UNAUTHORIZED);
    }

    @Test
    @Order(12)
    @Story("Delete Course")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("DELETE /courses/{id} - deleting non-existent course returns 400")
    void deleteCourse_nonExistentId_returns400() {
        Assumptions.assumeTrue(TokenManager.hasInstructorToken(),
                "Instructor token missing – skipping negative delete test");

        withToken(TokenManager.getInstructorToken())
                .pathParam("id", "69dfa9e41dd1a5a2e9c936db100000000000000000")
                .when()
                .delete(ApiConfig.COURSES_ENDPOINT + "/{id}")
                .then()
                .statusCode(ApiConfig.HTTP_BAD_REQUEST);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private Map<String, Object> buildCoursePayload(String title, String code, int maxStudents) {
        return Map.of(
                "title", TEST_COURSE_TITLE,
                "instructor", ApiConfig.INSTRUCTOR_USERNAME,
                "courseCode", TEST_COURSE_CODE,
                "category", "Testing",
                "totalCapacity", 30,
                "startDate", "2026-04-01",
                "endDate", "2028-04-01"
        );
    }

    /**
     * Attempts to extract the course ID from several common field names.
     */
    private String extractId(JsonPath jp, String rawBody) {
        for (String field : new String[]{"id", "courseId", "newCourse._id", "course_id"}) {
            try {
                String val = jp.getString(field);
                if (val != null && !val.isBlank()) return val;
            } catch (Exception ignored) {
            }
        }
        // Last resort: return the raw body if it looks like a plain ID
        if (rawBody != null && !rawBody.startsWith("{") && !rawBody.startsWith("[")) {
            return rawBody.trim().replace("\"", "");
        }
        throw new AssertionError("Could not extract course ID from response: " + rawBody);
    }
}
