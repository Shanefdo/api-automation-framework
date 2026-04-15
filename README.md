# Course Enrollment API – Test Framework

A production-ready Java 21 API test framework using **REST Assured**, **JUnit 5**, and **Allure** reporting.

---

## Project Structure

```
course-enrollment-tests/
├── pom.xml
└── src/
    └── test/
        ├── java/com/courseenrollment/
        │   ├── config/
        │   │   └── ApiConfig.java            ← All URLs, credentials, HTTP codes
        │   ├── utils/
        │   │   ├── TokenManager.java         ← Thread-safe token store
        │   │   └── TestDataStore.java        ← Shared resource IDs between tests
        │   └── tests/
        │       ├── BaseTest.java             ← RestAssured setup + helpers
        │       ├── ServerStatusTest.java    ← GET /status
        │       ├── AuthenticationTest.java  ← Instructor & Student login
        │       ├── CourseTest.java          ← Course CRUD + search + availability
        │       ├── EnrolmentTest.java       ← Enrol, active, history, drop
        │       └── EndToEndJourneyTest.java ← Full business flow (11 steps)
        └── resources/
            └── logback-test.xml              ← Logging configuration
```

---

## Technology Stack

| Library          | Version | Purpose                              |
|------------------|---------|--------------------------------------|
| Java             | 21      | Language                             |
| REST Assured     | 5.4.0   | HTTP client & assertions             |
| JUnit 5          | 5.10.2  | Test framework                       |
| AssertJ          | 3.26.0  | Fluent assertions                    |
| Jackson          | 2.17.1  | JSON serialisation                   |
| Allure           | 2.27.0  | HTML test reports                    |
| Logback          | 1.5.6   | Structured logging                   |
| Maven Surefire   | 3.2.5   | Test runner                          |

---

## Prerequisites

- **Java 21+** (`java -version`)
- **Maven 3.9+** (`mvn -version`)
- Internet access to reach `https://courseenrollmentapimanagementsystem.onrender.com`

---

## Running the Tests

### Run all tests
```bash
mvn clean test
```

### Run a single test class
```bash
mvn clean test -Dtest=CCourseTest
```

### Run just the E2E journey
```bash
mvn clean test -Dtest=EEndToEndJourneyTest
```

### Generate and open the Allure report
```bash
mvn allure:serve
```

---

## Test Execution Order

Tests are named with letter prefixes to enforce alphabetical execution:

| Class                    | Coverage                                      |
|--------------------------|-----------------------------------------------|
| `ServerStatusTest`      | GET /status — confirms server is running      |
| `AuthenticationTest`    | Instructor + student login, token uniqueness  |
| `CourseTest`            | Create, search all, search by title, instructor search, availability, delete |
| `EnrolmentTest`         | Enrol, active, history, drop + negative cases |
| `EndToEndJourneyTest`   | Full 11-step business journey                 |

---

## Test Coverage Summary

### Course Endpoints
| Test                                              | Endpoint                            | Method |
|---------------------------------------------------|-------------------------------------|--------|
| Instructor creates course                         | `/courses`                          | POST   |
| Unauthenticated create returns 401                | `/courses`                          | POST   |
| Create deletable course                           | `/courses`                          | POST   |
| Get all courses                                   | `/courses/all`                      | GET    |
| Search by title — known title                     | `/courses/title/{title}`            | GET    |
| Search by title — non-existent title              | `/courses/title/{title}`            | GET    |
| Search by instructor                              | `/courses/instructor/{instructor}`  | GET    |
| Check availability — valid code                   | `/courses/availability/{courseCode}`| GET    |
| Check availability — invalid code returns 404     | `/courses/availability/{courseCode}`| GET    |
| Delete course as instructor                       | `/courses/{id}`                     | DELETE |
| Delete without token returns 401                  | `/courses/{id}`                     | DELETE |
| Delete non-existent course returns 404            | `/courses/{id}`                     | DELETE |

### Enrolment Endpoints
| Test                                              | Endpoint                  | Method |
|---------------------------------------------------|---------------------------|--------|
| Student enrols in course                          | `/enrolments/enrol`       | POST   |
| Enrol without token returns 401                   | `/enrolments/enrol`       | POST   |
| Enrol in non-existent course returns 4xx          | `/enrolments/enrol`       | POST   |
| View active enrolments                            | `/enrolments/active`      | POST   |
| Active enrolments without token returns 401       | `/enrolments/active`      | POST   |
| View enrolment history                            | `/enrolments/history`     | POST   |
| History without token returns 401                 | `/enrolments/history`     | POST   |
| Drop enrolment                                    | `/enrolments/drop`        | POST   |
| Drop without token returns 401                    | `/enrolments/drop`        | POST   |

### End-to-End Journey (11 steps)
1. Instructor login
2. Instructor creates course
3. Student login
4. Student searches by title
5. Student checks availability
6. Student enrols
7. Student views active enrolments
8. Student views history
9. Student drops course
10. Confirm course no longer active
11. Instructor deletes course

---

## Configuration

All configuration is in `ApiConfig.java`:

```java
BASE_URL             = "https://courseenrollmentapimanagementsystem.onrender.com"
INSTRUCTOR_USERNAME  = "instructor_1696916916969169"
INSTRUCTOR_PASSWORD  = "secPass341"
STUDENT_USERNAME     = "student_1696916916969169"
STUDENT_PASSWORD     = "secPass341"
```

---

## Notes

- **Cold-start tolerance**: The first request to the Render-hosted API may take 30–60 seconds. The `AServerStatusTest` runs first to wake the server.
- **Token reuse**: Tokens are stored once per run in `TokenManager` and reused across tests in the same JVM session.
- **Resilient field extraction**: Token and ID extraction checks multiple common JSON field names (`token`, `accessToken`, `id`, `courseId`, etc.) so the framework adapts if the API uses non-standard naming.
- **Assumptions vs failures**: Tests use `Assumptions.assumeTrue()` for prerequisite checks — if an earlier step fails, dependent tests are *skipped* rather than *failed*, giving a cleaner picture of what actually broke.
