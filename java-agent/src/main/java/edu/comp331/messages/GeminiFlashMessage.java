package edu.comp331.messages;

import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

import edu.comp331.ToolCall;
import edu.comp331.responses.GeminiFlashModelResponse;

// valid types of messages that can be sent to the model
enum MessageType {
    USER,
    MODEL,
    TOOLRESULT,
    TOOLERROR
}

/**
 * Represents a message received from or sent to the model.
 * 
 * @param role             the role of the message (user, model, instruction,
 *                         tool)
 * @param content          the full String content of the message
 * @param toolCall         the tool call associated with the message, if any
 * @param thoughtSignature the unique identifier for the thought that generated
 *                         this message, if any
 */
public record GeminiFlashMessage(MessageType role, String content, ToolCall toolCall, String thoughtSignature)
        implements Message {

    public static GeminiFlashMessage user(String content) {
        return new GeminiFlashMessage(MessageType.USER, content, null, null);
    }

    public static GeminiFlashMessage model(String content, ToolCall toolCall, String thoughtSignature) {
        return new GeminiFlashMessage(MessageType.MODEL, content, toolCall, thoughtSignature);
    }

    public static GeminiFlashMessage toolResult(String content, ToolCall toolCall) {
        return new GeminiFlashMessage(MessageType.TOOLRESULT, content, toolCall, null);
    }

    public static GeminiFlashMessage toolError(String content, ToolCall toolCall) {
        return new GeminiFlashMessage(MessageType.TOOLERROR, content, toolCall, null);
    }

    public static Message fromModelResponse(GeminiFlashModelResponse response) {
        return GeminiFlashMessage.model(response.getText(), response.getToolCall(), response.getThoughtSignature());
    }

    /**
     * Converts the message to a JSON object.
     * 
     * @return the JSON object representing the message
     */
    @Override
    public JSONObject toJson() {
        // call appropriate helper method
        switch (role) {
            case USER:
                return userToJson();
            case MODEL:
                return modelToJson();
            case TOOLRESULT:
            case TOOLERROR:
                return toolResponseToJson();
            default:
                return null;
        }
    }

    /**
     * Helper method that converts user message to a JSONObject
     * 
     * @return the JSON object representing the user message
     */
    private JSONObject userToJson() {
        JSONObject json = new JSONObject()
                .put("role", "user");

        JSONArray parts = new JSONArray();
        if (this.content() != null) {
            parts.put(new JSONObject().put("text", this.content()));
        }

        json.put("parts", parts);

        return json;
    }

    /**
     * Helper method that converts model message to a JSONObject
     * 
     * @return the JSON object representing the model message
     */
    private JSONObject modelToJson() {
        JSONObject json = new JSONObject()
                .put("role", "model");

        JSONArray parts = new JSONArray();
        if (content != null) {
            JSONObject anonObject = new JSONObject().put("text", content);
            if (thoughtSignature != null) {
                anonObject.put("thoughtSignature", thoughtSignature);
            }
            parts.put(anonObject);
        }

        if (toolCall != null) {
            JSONObject toolCallJson = new JSONObject()
                    .put("id", toolCall.getId())
                    .put("name", toolCall.getToolName());

            JSONObject argsJson = new JSONObject();
            Map<String, String> argsMap = toolCall.getArgs();
            for (String key : argsMap.keySet()) {
                argsJson.put(key, argsMap.get(key));
            }
            toolCallJson.put("args", argsJson);
            JSONObject anonObject = new JSONObject();
            anonObject.put("functionCall", toolCallJson);
            if (thoughtSignature != null) {
                anonObject.put("thoughtSignature", thoughtSignature);
            }
            parts.put(anonObject);
        }

        json.put("parts", parts);

        return json;
    }

    /**
     * Helper method that converts tool response (output or error) to a JSONObject
     *
     * @return the JSON object representing the tool response
     */
    private JSONObject toolResponseToJson() {
        JSONObject json = new JSONObject();
        json.put("role", "user");
        JSONArray parts = new JSONArray();

        // only supports single string responses for now
        if (role == MessageType.TOOLRESULT || role == MessageType.TOOLERROR) {
            String toolResultType = role == MessageType.TOOLRESULT ? "output" : "error";
            parts.put(new JSONObject()
                    .put("functionResponse", new JSONObject()
                            .put("id", toolCall.getId())
                            .put("name", toolCall.getToolName())
                            .put("response", new JSONObject()
                                    .put(toolResultType, content))));
        }
        json.put("parts", parts);

        return json;
    }

    public String toString() {
        return toJson().toString();
    }
}
