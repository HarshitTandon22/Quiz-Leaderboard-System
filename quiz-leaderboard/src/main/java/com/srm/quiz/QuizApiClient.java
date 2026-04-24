package com.srm.quiz;

import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * HTTP client for the Quiz API.
 */
public class QuizApiClient {

    private static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public QuizApiClient() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Polls the quiz messages endpoint.
     *
     * @param regNo Registration number
     * @param poll  Poll index (0–9)
     * @return PollResponse from the API
     */
    public PollResponse poll(String regNo, int poll) throws IOException {
        String url = BASE_URL + "/quiz/messages?regNo=" + regNo + "&poll=" + poll;

        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Poll " + poll + " failed with HTTP " + response.code()
                        + ": " + (response.body() != null ? response.body().string() : "no body"));
            }
            String body = response.body().string();
            System.out.println("  Poll " + poll + " raw response: " + body);
            return objectMapper.readValue(body, PollResponse.class);
        }
    }

    /**
     * Submits the leaderboard.
     *
     * @param regNo       Registration number
     * @param leaderboard Sorted leaderboard entries
     * @return SubmitResponse from the API
     */
    public SubmitResponse submit(String regNo, List<LeaderboardEntry> leaderboard) throws IOException {
        String url = BASE_URL + "/quiz/submit";

        // Build request payload
        var payload = new java.util.HashMap<String, Object>();
        payload.put("regNo", regNo);
        payload.put("leaderboard", leaderboard);

        String jsonBody = objectMapper.writeValueAsString(payload);
        System.out.println("Submitting payload: " + jsonBody);

        RequestBody body = RequestBody.create(jsonBody, JSON);
        Request request = new Request.Builder()
                .url(url)
                .post(body)
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "{}";
            System.out.println("Submit response (" + response.code() + "): " + responseBody);

            if (!response.isSuccessful()) {
                throw new IOException("Submit failed with HTTP " + response.code() + ": " + responseBody);
            }
            return objectMapper.readValue(responseBody, SubmitResponse.class);
        }
    }
}
