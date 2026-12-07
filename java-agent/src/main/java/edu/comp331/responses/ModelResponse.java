package edu.comp331.responses;

import org.json.JSONObject;

import edu.comp331.ToolCall;
import edu.comp331.messages.Message;

/**
 * Generic interface for response from a model. Implementations of this
 * interface should provide methods to access the response data and convert it
 * to/from JSON format.
 */
public interface ModelResponse {

    /**
     * Creates a ModelResponse object from a JSON representation.
     * Should be implemented by concrete classes that implement this interface.
     * 
     * @param json the entire JSON response body from API call
     * @return the specific ModelResponse object
     */
    public static ModelResponse fromJson(JSONObject json) {
        return null;
    }

    public Message asMessage();

    public JSONObject toJson();

    public String getText();

    public String getResponseId();

    public boolean hasToolCall();

    public ToolCall getToolCall();
}
