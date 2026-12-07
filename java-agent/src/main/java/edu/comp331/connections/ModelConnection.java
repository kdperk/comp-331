package edu.comp331.connections;

import java.util.List;

import org.json.JSONArray;

import edu.comp331.messages.GeminiFlashMessage;
import edu.comp331.responses.ModelResponse;

/**
 * Generic interface for connecting to a language model.
 */
public interface ModelConnection {

    /***
     * Sends a prompt to the model and returns the response.
     * 
     * @param prompt  The prompt to send.
     * @param apiKey  The API key to use.
     * @param verbose Whether to print verbose output.
     * @return The response from the model.
     */
    public ModelResponse sendPrompt(List<GeminiFlashMessage> messages) throws java.io.IOException, InterruptedException;

    /***
     * Sends a prompt to the model and returns the response.
     * 
     * @param prompt  The prompt to send.
     * @param apiKey  The API key to use.
     * @param verbose Whether to print verbose output.
     * @param tools   The tools to use.
     * @return The response from the model.
     */
    public ModelResponse sendPrompt(List<GeminiFlashMessage> messages, JSONArray tools)
            throws java.io.IOException, InterruptedException;
}
