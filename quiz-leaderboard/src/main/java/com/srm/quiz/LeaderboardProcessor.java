package com.srm.quiz;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Processes quiz events: deduplicates and aggregates scores.
 *
 * Deduplication key: roundId + participant
 * If the same (roundId, participant) pair appears in multiple polls, it is counted only once.
 */
public class LeaderboardProcessor {

    // Stores the first-seen score for each unique (roundId::participant) key
    private final Map<String, QuizEvent> seenEvents = new LinkedHashMap<>();

    /**
     * Adds events from a poll response, ignoring duplicates.
     *
     * @param events List of events from a single poll
     */
    public void addEvents(List<QuizEvent> events) {
        if (events == null) return;

        for (QuizEvent event : events) {
            String key = event.getDeduplicationKey();
            if (seenEvents.containsKey(key)) {
                System.out.println("    [DUPLICATE SKIPPED] " + event);
            } else {
                seenEvents.put(key, event);
                System.out.println("    [ACCEPTED]          " + event);
            }
        }
    }

    /**
     * Computes the leaderboard sorted by totalScore descending.
     * Ties are broken alphabetically by participant name.
     *
     * @return Sorted list of leaderboard entries
     */
    public List<LeaderboardEntry> buildLeaderboard() {
        // Aggregate scores per participant
        Map<String, Integer> scoreMap = new LinkedHashMap<>();

        for (QuizEvent event : seenEvents.values()) {
            scoreMap.merge(event.getParticipant(), event.getScore(), Integer::sum);
        }

        // Sort by totalScore descending, then by name ascending for ties
        return scoreMap.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(e -> new LeaderboardEntry(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    /**
     * Computes the total score across all unique events.
     */
    public int computeTotalScore() {
        return seenEvents.values().stream()
                .mapToInt(QuizEvent::getScore)
                .sum();
    }

    /**
     * Returns count of unique events accepted (after deduplication).
     */
    public int getUniqueEventCount() {
        return seenEvents.size();
    }
}
