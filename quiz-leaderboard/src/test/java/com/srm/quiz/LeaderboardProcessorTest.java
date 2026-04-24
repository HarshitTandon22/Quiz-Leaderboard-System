package com.srm.quiz;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LeaderboardProcessorTest {

    private LeaderboardProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new LeaderboardProcessor();
    }

    @Test
    @DisplayName("Should correctly aggregate scores for unique events")
    void testAggregation() {
        processor.addEvents(Arrays.asList(
                new QuizEvent("R1", "Alice", 10),
                new QuizEvent("R1", "Bob", 20),
                new QuizEvent("R2", "Alice", 15)
        ));

        List<LeaderboardEntry> leaderboard = processor.buildLeaderboard();

        assertEquals(2, leaderboard.size());

        LeaderboardEntry top = leaderboard.get(0);
        assertEquals("Alice", top.getParticipant());
        assertEquals(25, top.getTotalScore()); // 10 + 15
    }

    @Test
    @DisplayName("Should deduplicate events with same roundId + participant")
    void testDeduplication() {
        // Poll 1
        processor.addEvents(Arrays.asList(
                new QuizEvent("R1", "Alice", 10),
                new QuizEvent("R1", "Bob", 20)
        ));
        // Poll 3 — duplicates of poll 1
        processor.addEvents(Arrays.asList(
                new QuizEvent("R1", "Alice", 10),
                new QuizEvent("R1", "Bob", 20)
        ));

        assertEquals(2, processor.getUniqueEventCount()); // duplicates ignored

        List<LeaderboardEntry> leaderboard = processor.buildLeaderboard();
        int bobScore = leaderboard.stream()
                .filter(e -> "Bob".equals(e.getParticipant()))
                .mapToInt(LeaderboardEntry::getTotalScore)
                .findFirst()
                .orElse(-1);

        assertEquals(20, bobScore); // Not 40
    }

    @Test
    @DisplayName("Should sort leaderboard by totalScore descending")
    void testSortingDescending() {
        processor.addEvents(Arrays.asList(
                new QuizEvent("R1", "Charlie", 5),
                new QuizEvent("R1", "Alice", 100),
                new QuizEvent("R1", "Bob", 50)
        ));

        List<LeaderboardEntry> leaderboard = processor.buildLeaderboard();

        assertEquals("Alice", leaderboard.get(0).getParticipant());
        assertEquals("Bob", leaderboard.get(1).getParticipant());
        assertEquals("Charlie", leaderboard.get(2).getParticipant());
    }

    @Test
    @DisplayName("Should correctly compute total score after deduplication")
    void testTotalScore() {
        processor.addEvents(Arrays.asList(
                new QuizEvent("R1", "Alice", 10),
                new QuizEvent("R1", "Bob", 20),
                new QuizEvent("R1", "Alice", 10) // duplicate — should be ignored
        ));

        assertEquals(30, processor.computeTotalScore()); // 10 + 20
    }

    @Test
    @DisplayName("Should handle empty events list")
    void testEmptyEvents() {
        processor.addEvents(Collections.emptyList());
        processor.addEvents(null);

        assertEquals(0, processor.getUniqueEventCount());
        assertEquals(0, processor.computeTotalScore());
        assertTrue(processor.buildLeaderboard().isEmpty());
    }

    @Test
    @DisplayName("Same participant, different rounds = both counted")
    void testSameParticipantDifferentRounds() {
        processor.addEvents(Arrays.asList(
                new QuizEvent("R1", "Alice", 10),
                new QuizEvent("R2", "Alice", 30) // different round — not a duplicate
        ));

        assertEquals(2, processor.getUniqueEventCount());
        List<LeaderboardEntry> lb = processor.buildLeaderboard();
        assertEquals(40, lb.get(0).getTotalScore());
    }

    @Test
    @DisplayName("Tie-breaking by name ascending")
    void testTieBreaking() {
        processor.addEvents(Arrays.asList(
                new QuizEvent("R1", "Zara", 50),
                new QuizEvent("R1", "Anna", 50)
        ));

        List<LeaderboardEntry> lb = processor.buildLeaderboard();
        assertEquals("Anna", lb.get(0).getParticipant()); // alphabetically first
        assertEquals("Zara", lb.get(1).getParticipant());
    }
}
