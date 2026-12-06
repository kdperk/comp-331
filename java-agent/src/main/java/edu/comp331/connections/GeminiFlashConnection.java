package edu.comp331.connections;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

import edu.comp331.Message;
import edu.comp331.ModelResponse;
import edu.comp331.ToolCall;
import edu.comp331.ToolRegistry;

/**
 * A class that handles the connection to the Gemini 3.8 Flash API.
 */
public class GeminiFlashConnection {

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
    public static ModelResponse sendPrompt(String prompt, String apiKey, boolean verbose, List<Message> history)
            throws java.io.IOException, InterruptedException {
        return sendPrompt(prompt, apiKey, verbose, null, history);
    }

    /**
     * Sends a prompt to the Gemini API, optionally including tool declarations.
     *
     * @param prompt  String containing the prompt to pass along
     * @param apiKey  String Gemini API key to use for the request
     * @param verbose boolean whether to print verbose output
     * @param tools   Gemini tool declarations, or null to omit tools
     * @param history List of previous messages in the conversation
     * @return String containing the response from the Gemini API
     * @throws java.io.IOException
     * @throws InterruptedException
     */
    public static ModelResponse sendPrompt(String prompt, String apiKey, boolean verbose, JSONArray tools,
            List<Message> history)
            throws java.io.IOException, InterruptedException {

        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("Prompt must not be null or blank.");
        }
        if (prompt.length() > 5000) {
            throw new IllegalArgumentException("Prompt must not exceed 5000 characters.");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("Gemini API key must not be null or blank.");
        }

        String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent";

        JSONObject requestBody = createRequestBody(prompt, tools, history);

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        int maxRetries = 5;
        int attemptNum = 0;

        while (true) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(50))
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

            if (status >= 200 && status < 300) {
                JSONObject json = new JSONObject(response.body());

                JSONArray parts = json.getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts");

                JSONObject textObj = null;
                JSONObject funcObj = null;

                for (int i = 0; i < parts.length(); i++) {
                    if (parts.getJSONObject(i).has("text")) {
                        textObj = parts.getJSONObject(i);
                    } else if (parts.getJSONObject(i).has("functionCall")) {
                        funcObj = parts.getJSONObject(i);
                    }
                }

                String text = textObj == null ? null : textObj.getString("text");
                ToolCall toolCall = extractToolCall(funcObj);

                return new ModelResponse(text, toolCall);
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

    static JSONObject createRequestBody(String prompt, JSONArray tools, List<Message> history) {
        JSONObject requestBody = new JSONObject();

        JSONArray contents = new JSONArray();
        history.add(Message.user(prompt));
        for (Message message : history) {
            contents.put(message.toJson());
        }

        requestBody.put("contents", contents);

        if (tools != null && !tools.isEmpty()) {
            requestBody.put("tools", tools);
        }

        return requestBody;
    }

    private static ToolCall extractToolCall(JSONObject funcObj) {
        ToolCall call = null;

        if (funcObj != null) {
            String toolName = funcObj.getString("name");
            JSONObject argsObj = funcObj.getJSONObject("args");
            String path = argsObj.optString("path", null);
            String content = argsObj.optString("content", null);

            if (argsObj.length() > 0 && path == null) {
                throw new IllegalArgumentException(
                        "Function call arguments must include 'path' if any arguments are provided.");
            }

            String[] args = new String[argsObj.length()];
            args[0] = path;
            args[1] = content;

            call = new ToolCall(toolName, args);
        }

        return call;
    }
}
