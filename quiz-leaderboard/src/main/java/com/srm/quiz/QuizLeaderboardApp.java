package com.srm.quiz;

/**
 * Entry point for the Quiz Leaderboard System.
 * Usage: java -jar quiz-leaderboard.jar <regNo>
 */
public class QuizLeaderboardApp {

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java -jar quiz-leaderboard.jar <regNo>");
            System.err.println("Example: java -jar quiz-leaderboard.jar 2024CS101");
            System.exit(1);
        }

        String regNo = args[0];
        System.out.println("===========================================");
        System.out.println("  Quiz Leaderboard System — SRM Assignment");
        System.out.println("===========================================");
        System.out.println("Registration Number: " + regNo);
        System.out.println();

        QuizService service = new QuizService();
        service.run(regNo);
    }
}
