package edu.comp331.connections;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import edu.comp331.adapters.GeminiToolSchemaAdapter;
import edu.comp331.messages.GeminiFlashMessage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GeminiFlashConnectionTest {

    @Test
    void requestBodyOmitsToolsWhenNoneAreProvided() {
        GeminiFlashConnection connection = new GeminiFlashConnection("dummyApiKey", false);
        JSONObject requestBody = connection.createRequestBody(
                new ArrayList<>(List.of(GeminiFlashMessage.user("test prompt"))),
                null);

        assertEquals("test prompt",
                requestBody.getJSONArray("contents").getJSONObject(0)
                        .getJSONArray("parts").getJSONObject(0).getString("text"));
        assertFalse(requestBody.has("tools"));
    }

    @Test
    void requestBodyIncludesProvidedGeminiTools() throws IOException {
        JSONArray tools = GeminiToolSchemaAdapter.loadTools();
        GeminiFlashConnection connection = new GeminiFlashConnection("dummyApiKey", false);
        JSONObject requestBody = connection.createRequestBody(
                new ArrayList<>(List.of(GeminiFlashMessage.user("test prompt"))),
                tools);

        assertEquals(tools.toString(), requestBody.getJSONArray("tools").toString());
    }
}
