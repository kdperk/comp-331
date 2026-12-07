package edu.comp331.responses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import edu.comp331.ToolCall;

class GeminiFlashModelResponseTest {

    private static final String FIXTURE_DIRECTORY = "src/test/java/edu/comp331";

    @Test
    void parsesExampleGeminiFunctionCallResponse() throws IOException {
        JSONObject json = readFixture("example_gemini_response.json");

        GeminiFlashModelResponse response = GeminiFlashModelResponse.fromJson(json);

        assertNull(response.getText());
        assertEquals("hdgUa-KiJZ6l_uMPo5jSsAk", response.getResponseId());
        assertEquals(
                json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
                        .getJSONArray("parts").getJSONObject(0).getString("thoughtSignature"),
                response.getThoughtSignature());
        assertTrue(response.hasToolCall());
        assertEquals("call_12525331346249787120", response.getToolCall().getId());
        assertEquals("get_files_info", response.getToolCall().getToolName());
        assertEquals(Map.of("path", "."), response.getToolCall().getArgs());
    }

    @Test
    void parsesTextOnlyResponseWithoutToolCall() {
        JSONObject json = new JSONObject()
                .put("responseId", "response-456")
                .put("candidates", new JSONArray()
                        .put(new JSONObject()
                                .put("content", new JSONObject()
                                        .put("role", "model")
                                        .put("parts", new JSONArray()
                                                .put(new JSONObject().put("text", "Done."))))));

        GeminiFlashModelResponse response = GeminiFlashModelResponse.fromJson(json);

        assertEquals("Done.", response.getText());
        assertEquals("response-456", response.getResponseId());
        assertNull(response.getThoughtSignature());
        assertFalse(response.hasToolCall());
    }

    @Test
    void parsesTextOnlyResponseWithThoughtSignature() {
        JSONObject json = new JSONObject()
                .put("responseId", "response-with-signature")
                .put("candidates", new JSONArray()
                        .put(new JSONObject()
                                .put("content", new JSONObject()
                                        .put("role", "model")
                                        .put("parts", new JSONArray()
                                                .put(new JSONObject()
                                                        .put("text", "The sandbox is ready.")
                                                        .put("thoughtSignature", "text-signature"))))));

        GeminiFlashModelResponse response = GeminiFlashModelResponse.fromJson(json);

        assertEquals("The sandbox is ready.", response.getText());
        assertEquals("text-signature", response.getThoughtSignature());
        assertEquals("response-with-signature", response.getResponseId());
        assertFalse(response.hasToolCall());
    }

    @Test
    void parsesFunctionCallWithNoArguments() {
        JSONObject json = new JSONObject()
                .put("candidates", new JSONArray()
                        .put(new JSONObject()
                                .put("content", new JSONObject()
                                        .put("parts", new JSONArray()
                                                .put(new JSONObject()
                                                        .put("functionCall", new JSONObject()
                                                                .put("id", "call-no-args")
                                                                .put("name", "run_java_tests")
                                                                .put("args", new JSONObject())))))));

        GeminiFlashModelResponse response = GeminiFlashModelResponse.fromJson(json);

        assertNotNull(response.getToolCall());
        assertEquals("run_java_tests", response.getToolCall().getToolName());
        assertEquals(Map.of(), response.getToolCall().getArgs());
    }

    @Test
    void serializesTextOnlyResponseWithThoughtSignature() {
        GeminiFlashModelResponse response = new GeminiFlashModelResponse(
                "The sandbox is ready.", null, "text-signature", "response-text");

        JSONObject json = response.toJson();

        assertEquals("model", json.getString("role"));
        JSONArray parts = json.getJSONArray("parts");
        assertEquals(1, parts.length());
        JSONObject textPart = parts.getJSONObject(0);
        assertEquals("The sandbox is ready.", textPart.getString("text"));
        assertEquals("text-signature", textPart.getString("thoughtSignature"));
        assertFalse(textPart.has("functionCall"));
    }

    @Test
    void serializesFunctionCallAndThoughtSignatureInTheSamePart() {
        ToolCall call = new ToolCall("call-789", "get_files_info", Map.of("path", "."));
        GeminiFlashModelResponse response = new GeminiFlashModelResponse(
                null, call, "signature-value", "response-789");

        JSONObject json = response.toJson();

        assertEquals("model", json.getString("role"));
        JSONArray parts = json.getJSONArray("parts");
        assertEquals(1, parts.length());

        JSONObject functionPart = parts.getJSONObject(0);
        assertEquals("signature-value", functionPart.getString("thoughtSignature"));
        JSONObject functionCall = functionPart.getJSONObject("functionCall");
        assertEquals("call-789", functionCall.getString("id"));
        assertEquals("get_files_info", functionCall.getString("name"));
        assertEquals(".", functionCall.getJSONObject("args").getString("path"));
    }

    private JSONObject readFixture(String filename) throws IOException {
        return new JSONObject(Files.readString(Path.of(FIXTURE_DIRECTORY, filename)));
    }
}
