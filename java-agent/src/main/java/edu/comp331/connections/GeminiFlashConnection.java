package edu.comp331.connections;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

import edu.comp331.messages.GeminiFlashMessage;
import edu.comp331.responses.GeminiFlashModelResponse;

/**
 * A class that handles the connection to the Gemini 3.8 Flash API.
 */
public class GeminiFlashConnection implements ModelConnection {

    private String apiKey;
    private boolean verbose;
    private String instructions; // general instructions to provide to the model, if any
                                 // appended to each prompt if present

    public GeminiFlashConnection(String apiKey) {
        this.apiKey = apiKey;
        this.verbose = false;
        this.instructions = null;
    }

    public GeminiFlashConnection(String apiKey, boolean verbose) {
        this.apiKey = apiKey;
        this.verbose = verbose;
        this.instructions = null;
    }

    public GeminiFlashConnection(String apiKey, boolean verbose, String instructions) {
        this.apiKey = apiKey;
        this.verbose = verbose;
        this.instructions = instructions;
    }

    /**
     * Sends a prompt to the Gemini API and returns the response.
     * 
     * @param prompt  String containing the prompt to pass along
     * @param apiKey  String Gemini API key to use for the request
     * @param verbose boolean whether to print verbose output
     * @return String containing the response from the Gemini API
     * @throws java.io.IOException
     * @throws InterruptedException
     */

    public GeminiFlashModelResponse sendPrompt(List<GeminiFlashMessage> messages)
            throws java.io.IOException, InterruptedException {
        return sendPrompt(messages, null);
    }

    /**
     * Sends a prompt to the Gemini API, optionally including tool declarations.
     *
     * @param messages   List of messages in the conversation
     * @param apiKey     String Gemini API key to use for the request
     * @param verbose    boolean whether to print verbose output
     * @param tools      Gemini tool declarations, or null to omit tools
     * @param responseId String containing the response ID from the Gemini API
     * @return String containing the response from the Gemini API
     * @throws java.io.IOException
     * @throws InterruptedException
     */
    public GeminiFlashModelResponse sendPrompt(List<GeminiFlashMessage> messages, JSONArray tools)
            throws java.io.IOException, InterruptedException {

        if (messages == null || messages.isEmpty() || messages.get(0) == null) {
            throw new IllegalArgumentException("Prompt must not be null or blank.");
        }
        /*
         * if (prompt.length() > 5000) {
         * throw new
         * IllegalArgumentException("Prompt must not exceed 5000 characters.");
         * }
         */
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("Gemini API key must not be null or blank.");
        }

        String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent";

        JSONObject requestBody = createRequestBody(messages, tools);

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        int maxRetries = 5;
        int attemptNum = 0;

        while (true) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                    .build();

            if (verbose) {
                System.out.println("Sending request to Gemini, attempt " + (attemptNum + 1) + "...");
            }

            HttpResponse<String> response;

            response = client.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();

            // request was successful, parse the response and return it
            if (status >= 200 && status < 300) {
                JSONObject json = new JSONObject(response.body());
                return GeminiFlashModelResponse.fromJson(json);
            }

            boolean retryable = status == 500 || status == 502 || status == 503;

            // If the request failed and is not retryable, or if we've exhausted our
            // retries, throw an exception
            if (!retryable || attemptNum >= maxRetries) {
                throw new java.io.IOException(
                        "Gemini request failed with HTTP status " + status
                                + ": " + response.body());
            }

            long delaySeconds = 1L << attemptNum; // exponential backoff: 1, 2, 4, 8, 16 seconds

            if (verbose) {
                System.out.println(
                        "Gemini returned HTTP " + status
                                + ". Retrying in " + delaySeconds + " second(s)...");
            }

            Thread.sleep(delaySeconds * 1000L);
            attemptNum++;

        }
    }

    /**
     * Creates a request body for the Gemini API call, including the message history
     * and optional tool declarations.
     * 
     * @param messages list of Message objects representing the conversation history
     * @param tools    JSONArray of tool declarations
     * @return JSONObject representing the request body for the Gemini API call
     */
    public JSONObject createRequestBody(List<GeminiFlashMessage> messages, JSONArray tools) {
        JSONObject requestBody = new JSONObject();
        if (instructions != null && !instructions.isBlank()) {
            requestBody.put("systemInstruction", new JSONObject()
                    .put("parts", new JSONArray()
                            .put(new JSONObject().put("text", instructions))));
        }

        JSONArray contents = new JSONArray();

        for (GeminiFlashMessage message : messages) {
            contents.put(message.toJson());
        }

        requestBody.put("contents", contents);

        if (tools != null && !tools.isEmpty()) {
            requestBody.put("tools", tools);
        }

        return requestBody;
    }
}
