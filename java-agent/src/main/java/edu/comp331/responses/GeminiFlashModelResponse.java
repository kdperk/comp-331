package edu.comp331.responses;

import java.util.Map;
import java.util.stream.Collectors;

import org.json.JSONArray;
import org.json.JSONObject;

import edu.comp331.ToolCall;
import edu.comp331.messages.GeminiFlashMessage;

/**
 * Represents a response from the Gemini 3.8 Flash API, including the text of
 * the response, any tool call information, and the unique thought signature
 * associated with the response.
 */
public class GeminiFlashModelResponse implements ModelResponse {
    private String text;
    private ToolCall toolCall;
    private String thoughtSignature;
    private String responseId;

    public GeminiFlashModelResponse(String text, ToolCall toolCall, String thoughtSignature, String responseId) {
        this.text = text; // text response from the model
        this.toolCall = toolCall; // requested tool call
        this.thoughtSignature = thoughtSignature; // unique identifier for the thought that generated this response
        this.responseId = responseId; // separate identifier from toolCall id
    }

    public String getThoughtSignature() {
        return thoughtSignature;
    }

    public String getResponseId() {
        return responseId;
    }

    public String getText() {
        return text;
    }

    public ToolCall getToolCall() {
        return toolCall;
    }

    /**
     * Converts response to a Message object to preserve chat sequence history.
     * 
     * @return GeminiFlashMessage object
     */
    @Override
    public GeminiFlashMessage asMessage() {
        return GeminiFlashMessage.model(text, toolCall, thoughtSignature);
    }

    public boolean hasToolCall() {
        return toolCall != null;
    }

    /**
     * Converts the GeminiFlashModelResponse to a JSONObject
     * 
     * @return JSONObject representation of the GeminiFlashModelResponse
     */
    @Override
    public JSONObject toJson() {
        JSONObject json = new JSONObject()
                .put("role", "model");

        JSONArray parts = new JSONArray();
        if (this.getText() != null) {
            JSONObject anonObject = new JSONObject().put("text", this.getText());
            if (this.getThoughtSignature() != null) {
                anonObject.put("thoughtSignature", this.getThoughtSignature());
            }
            parts.put(anonObject);
        }

        if (this.hasToolCall()) {
            ToolCall toolCall = this.getToolCall();

            JSONObject toolCallJson = new JSONObject()
                    .put("id", toolCall.getId())
                    .put("name", toolCall.getToolName());

            JSONObject argsJson = new JSONObject();
            Map<String, String> argsMap = toolCall.getArgs();
            for (String key : argsMap.keySet()) {
                argsJson.put(key, argsMap.get(key));
            }
            toolCallJson.put("args", argsJson);

            JSONObject anonObject = new JSONObject().put("functionCall", toolCallJson);
            if (this.getThoughtSignature() != null) {
                anonObject.put("thoughtSignature", this.getThoughtSignature());
            }
            parts.put(anonObject);
        }

        json.put("parts", parts);

        return json;
    }

    /**
     * Creates a GeminiFlashModelResponse from a JSONObject returned by the Gemini
     * 3.8 Flash API.
     * 
     * @param json the entire JSON response body from API call
     * @return GeminiFlashModelResponse object
     */
    public static GeminiFlashModelResponse fromJson(JSONObject json) {
        String responseId = json.optString("responseId", null);

        JSONArray parts = json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts");
        String thoughtSignature = null;

        JSONObject textObj = null;
        JSONObject funcObj = null;

        for (int i = 0; i < parts.length(); i++) {
            if (parts.getJSONObject(i).has("text")) {
                textObj = parts.getJSONObject(i);
                thoughtSignature = textObj.optString("thoughtSignature", null);
            } else if (parts.getJSONObject(i).has("functionCall")) {
                funcObj = parts.getJSONObject(i).getJSONObject("functionCall");
                thoughtSignature = parts.getJSONObject(i).optString("thoughtSignature", null);
            }
        }

        String text = textObj == null ? null : textObj.getString("text");
        ToolCall toolCall = extractToolCall(funcObj);

        return new GeminiFlashModelResponse(text, toolCall, thoughtSignature, responseId);
    }

    /**
     * Extracts a ToolCall object from a JSONObject representing a function call.
     * 
     * @param funcObj the "functionDeclarations" JSONObject from API response
     * @return ToolCall object
     */
    private static ToolCall extractToolCall(JSONObject funcObj) {
        ToolCall call = null;

        if (funcObj != null) {
            // assumes the required fields are present in funcObj
            // undefined behavior if something is missing

            // System.out.println(funcObj.toString(2));

            String id = funcObj.optString("id", null);
            String toolName = funcObj.getString("name");
            JSONObject argsObj = funcObj.getJSONObject("args");

            // currently only supports these specific arguments
            String path = null;
            String content = null;
            Map<String, String> argsMap = new java.util.HashMap<>();

            if (argsObj != null && !argsObj.isEmpty()) {
                path = argsObj.optString("path", null);
                content = argsObj.optString("content", null);
                if (path == null) {
                    throw new IllegalArgumentException(
                            "Function call arguments must include 'path' if any arguments are provided.");
                }

                /*
                 * String[] args = new String[argsObj.length()];
                 * args[0] = path;
                 * if (content != null) {
                 * args[1] = content;
                 * }
                 */

                // convert JSONObject of arguments to Map<String, String>
                argsMap = argsObj.keySet().stream().collect(Collectors.toMap(
                        key -> key,
                        key -> String.valueOf(argsObj.get(key))));
            }

            call = new ToolCall(id, toolName, argsMap);
        }

        return call;
    }
}
