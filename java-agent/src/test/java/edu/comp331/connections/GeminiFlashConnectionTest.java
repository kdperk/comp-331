package edu.comp331.connections;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import edu.comp331.adapters.GeminiToolSchemaAdapter;

import java.io.IOException;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GeminiFlashConnectionTest {

    @Test
    void requestBodyOmitsToolsWhenNoneAreProvided() {
        JSONObject requestBody = GeminiFlashConnection.createRequestBody("test prompt", null, new ArrayList<>());

        assertEquals("test prompt",
                requestBody.getJSONArray("contents").getJSONObject(0)
                        .getJSONArray("parts").getJSONObject(0).getString("text"));
        assertFalse(requestBody.has("tools"));
    }

    @Test
    void requestBodyIncludesProvidedGeminiTools() throws IOException {
        JSONArray tools = GeminiToolSchemaAdapter.loadTools();

        JSONObject requestBody = GeminiFlashConnection.createRequestBody("test prompt", tools, new ArrayList<>());

        assertEquals(tools.toString(), requestBody.getJSONArray("tools").toString());
    }
}
