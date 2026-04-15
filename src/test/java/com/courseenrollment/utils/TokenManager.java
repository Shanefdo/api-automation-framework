package com.courseenrollment.utils;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe singleton store for authentication tokens obtained during test runs.
 * Tokens are fetched once per test suite run and reused across tests.
 */
public final class TokenManager {

    private TokenManager() {
    }

    private static final AtomicReference<String> instructorToken = new AtomicReference<>();
    private static final AtomicReference<String> studentToken = new AtomicReference<>();

    public static void setInstructorToken(String token) {
        instructorToken.set(token);
    }

    public static String getInstructorToken() {
        return instructorToken.get();
    }

    public static void setStudentToken(String token) {
        studentToken.set(token);
    }

    public static String getStudentToken() {
        return studentToken.get();
    }

    public static boolean hasInstructorToken() {
        return instructorToken.get() != null && !instructorToken.get().isBlank();
    }

    public static boolean hasStudentToken() {
        return studentToken.get() != null && !studentToken.get().isBlank();
    }

    public static void clearAll() {
        instructorToken.set(null);
        studentToken.set(null);
    }
}
