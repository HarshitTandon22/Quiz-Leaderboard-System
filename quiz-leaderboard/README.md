# Quiz Leaderboard System — SRM Internship Assignment

## Overview

This Java application solves the Quiz Leaderboard backend integration problem:

1. **Polls** the validator API 10 times (poll 0–9) with mandatory 5-second delays
2. **Deduplicates** API response data using `(roundId + participant)` as the unique key
3. **Aggregates** scores per participant (only unique events count)
4. **Builds** a leaderboard sorted by `totalScore` descending
5. **Submits** the leaderboard exactly once

---

## Prerequisites

| Tool  | Version    |
|-------|------------|
| Java  | 11 or higher |
| Maven | 3.6+       |

Check your versions:
```bash
java -version
mvn -version
```

---

## Project Structure

```
quiz-leaderboard/
├── pom.xml
├── README.md
└── src/
    ├── main/java/com/srm/quiz/
    │   ├── QuizLeaderboardApp.java   ← Entry point
    │   ├── QuizService.java          ← Orchestrates the full flow
    │   ├── QuizApiClient.java        ← HTTP calls (GET poll, POST submit)
    │   ├── LeaderboardProcessor.java ← Deduplication + aggregation logic
    │   ├── QuizEvent.java            ← Model: single score event
    │   ├── PollResponse.java         ← Model: poll API response
    │   ├── LeaderboardEntry.java     ← Model: leaderboard entry
    │   └── SubmitResponse.java       ← Model: submit API response
    └── test/java/com/srm/quiz/
        └── LeaderboardProcessorTest.java ← Unit tests
```

---

## How to Build

```bash
# Clone / navigate to project
cd quiz-leaderboard

# Build and package (runs tests too)
mvn clean package

# Skip tests (faster)
mvn clean package -DskipTests
```

This produces `target/quiz-leaderboard.jar`.

---

## How to Run

```bash
java -jar target/quiz-leaderboard.jar <YOUR_REGISTRATION_NUMBER>
```

**Example:**
```bash
java -jar target/quiz-leaderboard.jar 2024CS101
```

The app will:
- Poll 10 times (takes ~45 seconds due to mandatory delays)
- Print all events and which ones are duplicates
- Print the final leaderboard
- Submit and show the result

---

## How to Run Tests

```bash
mvn test
```

Tests cover:
- Score aggregation
- Duplicate detection and ignoring
- Leaderboard sorting (descending by score)
- Total score calculation
- Empty/null inputs
- Same participant across different rounds (not a duplicate)
- Tie-breaking (alphabetical)

---

## Deduplication Logic

The key insight: the same `(roundId, participant)` combination appearing in multiple polls is a **duplicate** and must be ignored.

```
Poll 1 → R1::Alice score=10   → ACCEPTED  (first seen)
Poll 3 → R1::Alice score=10   → SKIPPED   (duplicate)
Poll 5 → R2::Alice score=30   → ACCEPTED  (different round)

Alice total = 10 + 30 = 40  ✅
```

---

## Dependencies

- **Jackson Databind** — JSON serialization/deserialization
- **OkHttp** — HTTP client
- **JUnit 5** — Unit testing
