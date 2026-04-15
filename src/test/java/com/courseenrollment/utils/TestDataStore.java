package com.courseenrollment.utils;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Shared in-memory store for resource IDs created during test execution.
 * Allows later test classes to reference courses created earlier without
 * repeating API calls.
 */
public final class TestDataStore {

    private TestDataStore() {
    }

    // Course created by CourseTests – used in enrolment flow
    private static final AtomicReference<String> createdCourseId = new AtomicReference<>();
    private static final AtomicReference<String> createdCourseCode = new AtomicReference<>();
    private static final AtomicReference<String> createdCourseTitle = new AtomicReference<>();

    // Course created specifically for deletion test
    private static final AtomicReference<String> deletableCourseId = new AtomicReference<>();

    private static final AtomicReference<String> deletableTitle = new AtomicReference<>();
    private static final AtomicReference<String> deletableCode = new AtomicReference<>();

    // Enrolment reference created in the E2E journey
    private static final AtomicReference<String> enrolmentId = new AtomicReference<>();

    // ── Course setters / getters ──────────────────────────────────────────────

    public static void setCreatedCourseId(String id) {
        createdCourseId.set(id);
    }

    public static String getCreatedCourseId() {
        return createdCourseId.get();
    }

    public static void setCreatedCourseCode(String code) {
        createdCourseCode.set(code);
    }

    public static String getCreatedCourseCode() {
        return createdCourseCode.get();
    }

    public static void setCreatedCourseTitle(String t) {
        createdCourseTitle.set(t);
    }

    public static String getCreatedCourseTitle() {
        return createdCourseTitle.get();
    }

    public static void setDeletableCourseId(String id) {
        deletableCourseId.set(id);
    }

    public static String getDeletableCourseId() {
        return deletableCourseId.get();
    }

    public static void setDeletableCourseTitle(String t) {
        deletableTitle.set(t);
    }

    public static void setDeletableCourseCode(String code) {
        deletableCode.set(code);
    }

    // ── Enrolment setters / getters ───────────────────────────────────────────

    public static void setEnrolmentId(String id) {
        enrolmentId.set(id);
    }

    public static String getEnrolmentId() {
        return enrolmentId.get();
    }
}
