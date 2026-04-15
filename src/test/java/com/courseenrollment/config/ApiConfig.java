package com.courseenrollment.config;

/**
 * Central configuration for the Course Enrollment API test framework.
 * All base URLs, timeouts, and shared constants live here.
 */
public final class ApiConfig {

    private ApiConfig() {
    }

    // ── Server ────────────────────────────────────────────────────────────────
    public static final String BASE_URL = "https://courseenrollmentapimanagementsystem.onrender.com";
    public static final int CONNECT_TIMEOUT = 60_000;   // ms – first cold-start may be slow
    public static final int READ_TIMEOUT = 30_000;   // ms

    // ── Endpoints ─────────────────────────────────────────────────────────────
    public static final String STATUS_ENDPOINT = "/status";
    public static final String INSTRUCTOR_LOGIN_ENDPOINT = "/instructor/login";
    public static final String STUDENT_LOGIN_ENDPOINT = "/student/login";
    public static final String COURSES_ENDPOINT = "/courses";
    public static final String COURSES_ALL_ENDPOINT = "/courses/all";
    public static final String COURSES_TITLE_ENDPOINT = "/courses/title/{title}";
    public static final String COURSES_INSTRUCTOR_ENDPOINT = "/courses/instructor/{instructor}";
    public static final String COURSES_AVAILABILITY_ENDPOINT = "/courses/availability/{courseCode}";
    public static final String ENROLMENTS_ENROL_ENDPOINT = "/enrolments/enrol";
    public static final String ENROLMENTS_DROP_ENDPOINT = "/enrolments/drop";
    public static final String ENROLMENTS_HISTORY_ENDPOINT = "/enrolments/history";
    public static final String ENROLMENTS_ACTIVE_ENDPOINT = "/enrolments/active";

    // ── Test Credentials ──────────────────────────────────────────────────────
    public static final String INSTRUCTOR_USERNAME = "instructor_1696916916969169";
    public static final String INSTRUCTOR_PASSWORD = "secPass341";
    public static final String STUDENT_USERNAME = "student_1696916916969169";
    public static final String STUDENT_PASSWORD = "secPass341";
    public static final String INVALID_PASSWORD = "invalidPassword123";

    // ── HTTP Status Codes ─────────────────────────────────────────────────────
    public static final int HTTP_OK = 200;
    public static final int HTTP_CREATED = 201;
    public static final int HTTP_NO_CONTENT = 204;
    public static final int HTTP_BAD_REQUEST = 400;
    public static final int HTTP_UNAUTHORIZED = 401;
    public static final int HTTP_NOT_FOUND = 404;
}
