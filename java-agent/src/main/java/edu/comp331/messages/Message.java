package edu.comp331.messages;

import org.json.JSONObject;

import edu.comp331.responses.ModelResponse;

/**
 * Generic interface for representing a message to or from a model.
 * Used to preserve chat sequence history and facilitate serialization to JSON.
 */
public interface Message {
    public static Message fromModelResponse(ModelResponse response) {
        return null;
    }

    public JSONObject toJson();
}
