package com.srm.quiz;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Represents the API response from POST /quiz/submit
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SubmitResponse {

    @JsonProperty("isCorrect")
    private boolean isCorrect;

    @JsonProperty("isIdempotent")
    private boolean isIdempotent;

    private int submittedTotal;
    private int expectedTotal;
    private String message;
    private int totalPollsMade;
    private int attemptCount;

    public SubmitResponse() {}

    public boolean isCorrect() { return isCorrect; }
    public void setIsCorrect(boolean correct) { isCorrect = correct; }

    public boolean isIdempotent() { return isIdempotent; }
    public void setIsIdempotent(boolean idempotent) { isIdempotent = idempotent; }

    public int getSubmittedTotal() { return submittedTotal; }
    public void setSubmittedTotal(int submittedTotal) { this.submittedTotal = submittedTotal; }

    public int getExpectedTotal() { return expectedTotal; }
    public void setExpectedTotal(int expectedTotal) { this.expectedTotal = expectedTotal; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public int getTotalPollsMade() { return totalPollsMade; }
    public void setTotalPollsMade(int totalPollsMade) { this.totalPollsMade = totalPollsMade; }

    public int getAttemptCount() { return attemptCount; }
    public void setAttemptCount(int attemptCount) { this.attemptCount = attemptCount; }

    @Override
    public String toString() {
        return "SubmitResponse{isCorrect=" + isCorrect + ", isIdempotent=" + isIdempotent +
               ", submittedTotal=" + submittedTotal + ", expectedTotal=" + expectedTotal +
               ", message='" + message + "', totalPollsMade=" + totalPollsMade +
               ", attemptCount=" + attemptCount + "}";
    }
}
