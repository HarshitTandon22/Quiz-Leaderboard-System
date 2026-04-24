package com.srm.quiz;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Orchestrates the full quiz leaderboard flow:
 * 1. Poll API 10 times (poll 0–9) with 5-second delays
 * 2. Deduplicate events using (roundId + participant) key
 * 3. Aggregate scores per participant
 * 4. Build sorted leaderboard
 * 5. Submit once
 * 6. Save results to result.json
 */
public class QuizService {

    private static final int TOTAL_POLLS = 10;
    private static final long POLL_DELAY_MS = 5_000; // 5 seconds mandatory delay
    private static final String RESULT_FILE = "result.json";

    private final QuizApiClient apiClient;
    private final LeaderboardProcessor processor;

    public QuizService() {
        this.apiClient = new QuizApiClient();
        this.processor = new LeaderboardProcessor();
    }

    /**
     * Runs the full flow for the given registration number.
     */
    public void run(String regNo) {
        // Step 1 & 2: Poll 10 times and collect/deduplicate events
        System.out.println("--- PHASE 1: Polling API (10 polls, 5s delay each) ---");
        for (int pollIndex = 0; pollIndex < TOTAL_POLLS; pollIndex++) {
            System.out.printf("%nPoll %d/%d%n", pollIndex + 1, TOTAL_POLLS);

            try {
                PollResponse response = apiClient.poll(regNo, pollIndex);

                if (response.getEvents() != null) {
                    System.out.printf("  Received %d event(s) from poll %d:%n",
                            response.getEvents().size(), pollIndex);
                    processor.addEvents(response.getEvents());
                } else {
                    System.out.println("  No events in this poll.");
                }
            } catch (IOException e) {
                System.err.println("  ERROR on poll " + pollIndex + ": " + e.getMessage());
                System.err.println("  Retrying once after 2 seconds...");
                sleep(2_000);
                try {
                    PollResponse response = apiClient.poll(regNo, pollIndex);
                    if (response.getEvents() != null) {
                        processor.addEvents(response.getEvents());
                    }
                } catch (IOException retryEx) {
                    System.err.println("  Retry also failed: " + retryEx.getMessage());
                }
            }

            // Mandatory 5-second delay between polls (skip after last poll)
            if (pollIndex < TOTAL_POLLS - 1) {
                System.out.println("  Waiting 5 seconds before next poll...");
                sleep(POLL_DELAY_MS);
            }
        }

        // Step 3 & 4: Build leaderboard
        System.out.println("\n--- PHASE 2: Processing Results ---");
        List<LeaderboardEntry> leaderboard = processor.buildLeaderboard();
        int totalScore = processor.computeTotalScore();
        int uniqueEvents = processor.getUniqueEventCount();

        System.out.printf("Unique events processed: %d%n", uniqueEvents);
        System.out.printf("Total combined score:    %d%n", totalScore);

        System.out.println("\nLeaderboard:");
        System.out.println("  Rank  Participant           Total Score");
        System.out.println("  ----  --------------------  -----------");
        for (int i = 0; i < leaderboard.size(); i++) {
            LeaderboardEntry entry = leaderboard.get(i);
            System.out.printf("  %-4d  %-20s  %d%n",
                    i + 1, entry.getParticipant(), entry.getTotalScore());
        }

        // Step 5: Submit once
        System.out.println("\n--- PHASE 3: Submitting Leaderboard ---");
        SubmitResponse submitResponse = null;
        try {
            submitResponse = apiClient.submit(regNo, leaderboard);

            System.out.println("\n=== SUBMISSION RESULT ===");
            System.out.println("Full Response:    " + submitResponse);
            System.out.println("Correct:          " + submitResponse.isCorrect());
            System.out.println("Idempotent:       " + submitResponse.isIdempotent());
            System.out.println("Submitted Total:  " + submitResponse.getSubmittedTotal());
            System.out.println("Expected Total:   " + submitResponse.getExpectedTotal());
            System.out.println("Message:          " + submitResponse.getMessage());
            System.out.println("Polls Made:       " + submitResponse.getTotalPollsMade());
            System.out.println("Attempt Count:    " + submitResponse.getAttemptCount());

            if (submitResponse.isCorrect()) {
                System.out.println("\n✅ SUCCESS! Your leaderboard submission is correct.");
            } else {
                System.out.println("\n❌ INCORRECT submission. Check your data and try again.");
            }
        } catch (IOException e) {
            System.err.println("Submit failed: " + e.getMessage());
        }

        // Step 6: Save results to JSON file
        saveResultsToJson(regNo, leaderboard, totalScore, uniqueEvents, submitResponse);
    }

    /**
     * Saves all results to a result.json file in the project root.
     */
    private void saveResultsToJson(String regNo, List<LeaderboardEntry> leaderboard,
                                    int totalScore, int uniqueEvents,
                                    SubmitResponse submitResponse) {
        System.out.println("\n--- PHASE 4: Saving Results to " + RESULT_FILE + " ---");

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.enable(SerializationFeature.INDENT_OUTPUT);

            // Build the result object as a LinkedHashMap to preserve insertion order
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("regNo", regNo);
            result.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            result.put("totalPolls", TOTAL_POLLS);
            result.put("uniqueEventsProcessed", uniqueEvents);
            result.put("totalCombinedScore", totalScore);

            // Leaderboard array
            List<Map<String, Object>> leaderboardList = new ArrayList<>();
            for (int i = 0; i < leaderboard.size(); i++) {
                LeaderboardEntry entry = leaderboard.get(i);
                Map<String, Object> entryMap = new LinkedHashMap<>();
                entryMap.put("rank", i + 1);
                entryMap.put("participant", entry.getParticipant());
                entryMap.put("totalScore", entry.getTotalScore());
                leaderboardList.add(entryMap);
            }
            result.put("leaderboard", leaderboardList);

            // Submission response details
            if (submitResponse != null) {
                Map<String, Object> submission = new LinkedHashMap<>();
                submission.put("submittedTotal", submitResponse.getSubmittedTotal());
                submission.put("expectedTotal", submitResponse.getExpectedTotal());
                submission.put("isCorrect", submitResponse.isCorrect());
                submission.put("isIdempotent", submitResponse.isIdempotent());
                submission.put("message", submitResponse.getMessage());
                submission.put("totalPollsMade", submitResponse.getTotalPollsMade());
                submission.put("attemptCount", submitResponse.getAttemptCount());
                result.put("submissionResponse", submission);
            } else {
                result.put("submissionResponse", "Submission failed — no response received");
            }

            // Write to file
            File outputFile = new File(RESULT_FILE);
            mapper.writeValue(outputFile, result);

            System.out.println("✅ Results saved to: " + outputFile.getAbsolutePath());

        } catch (IOException e) {
            System.err.println("❌ Failed to save results to JSON: " + e.getMessage());
        }
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
