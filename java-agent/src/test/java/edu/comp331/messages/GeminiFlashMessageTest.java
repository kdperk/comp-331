package edu.comp331.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import edu.comp331.ToolCall;

class GeminiFlashMessageTest {

    private static final String FIXTURE_DIRECTORY = "src/test/java/edu/comp331";
    private static final String CALL_ID = "call-123";
    private static final String TOOL_NAME = "get_files_info";

    @Test
    void serializesUserMessageAsGeminiUserContent() {
        JSONObject json = GeminiFlashMessage.user("List the sandbox files.").toJson();

        assertEquals("user", json.getString("role"));
        assertEquals("List the sandbox files.",
                json.getJSONArray("parts").getJSONObject(0).getString("text"));
    }

    @Test
    void serializesPromptFixtureAsGeminiUserContent() throws IOException {
        JSONObject prompt = readFixture("example_user_prompt.json");
        JSONObject expectedUserContent = prompt.getJSONArray("contents").getJSONObject(0);
        String promptText = expectedUserContent.getJSONArray("parts")
                .getJSONObject(0).getString("text");

        JSONObject actual = GeminiFlashMessage.user(promptText).toJson();

        assertEquals(expectedUserContent.getString("role"), actual.getString("role"));
        assertEquals(promptText, actual.getJSONArray("parts").getJSONObject(0).getString("text"));
    }

    @Test
    void serializesTextOnlyModelMessageWithThoughtSignature() {
        JSONObject json = GeminiFlashMessage
                .model("The sandbox is ready.", null, "signature-value")
                .toJson();

        assertEquals("model", json.getString("role"));
        JSONArray parts = json.getJSONArray("parts");
        assertEquals(1, parts.length());
        assertEquals("The sandbox is ready.", parts.getJSONObject(0).getString("text"));
        assertEquals("signature-value", parts.getJSONObject(0).getString("thoughtSignature"));
        assertFalse(parts.getJSONObject(0).has("functionCall"));
    }

    @Test
    void serializesFunctionCallWithThoughtSignature() {
        ToolCall call = new ToolCall(CALL_ID, TOOL_NAME, Map.of("path", "."));
        JSONObject json = GeminiFlashMessage
                .model(null, call, "signature-value")
                .toJson();

        assertEquals("model", json.getString("role"));
        JSONArray parts = json.getJSONArray("parts");
        assertEquals(1, parts.length());

        JSONObject functionPart = parts.getJSONObject(0);
        assertEquals("signature-value", functionPart.getString("thoughtSignature"));
        JSONObject functionCall = functionPart.getJSONObject("functionCall");
        assertEquals(CALL_ID, functionCall.getString("id"));
        assertEquals(TOOL_NAME, functionCall.getString("name"));
        assertEquals(".", functionCall.getJSONObject("args").getString("path"));
    }

    @Test
    void serializesToolResultAsFunctionResponse() {
        ToolCall call = new ToolCall(CALL_ID, TOOL_NAME, Map.of("path", "."));

        JSONObject functionResponse = GeminiFlashMessage.toolResult("mock directory listing", call)
                .toJson().getJSONArray("parts").getJSONObject(0).getJSONObject("functionResponse");

        assertEquals("user", GeminiFlashMessage.toolResult("mock directory listing", call)
                .toJson().getString("role"));
        assertEquals(CALL_ID, functionResponse.getString("id"));
        assertEquals(TOOL_NAME, functionResponse.getString("name"));
        assertEquals("mock directory listing",
                functionResponse.getJSONObject("response").getString("output"));
    }

    @Test
    void serializesToolResultInExampleUserResponseFixtureShape() throws IOException {
        JSONObject example = readFixture("example_user_response.json");
        JSONObject expectedFunctionResponse = example.getJSONArray("contents")
                .getJSONObject(2).getJSONArray("parts").getJSONObject(0)
                .getJSONObject("functionResponse");
        ToolCall call = new ToolCall(
                expectedFunctionResponse.getString("id"),
                expectedFunctionResponse.getString("name"),
                Map.of("path", "."));
        String output = expectedFunctionResponse.getJSONObject("response").getString("output");

        JSONObject actual = GeminiFlashMessage.toolResult(output, call).toJson();
        JSONObject actualFunctionResponse = actual.getJSONArray("parts")
                .getJSONObject(0).getJSONObject("functionResponse");

        assertEquals(expectedFunctionResponse.getString("id"), actualFunctionResponse.getString("id"));
        assertEquals(expectedFunctionResponse.getString("name"), actualFunctionResponse.getString("name"));
        assertEquals(expectedFunctionResponse.getJSONObject("response").toString(),
                actualFunctionResponse.getJSONObject("response").toString());
    }

    @Test
    void serializesToolErrorAsFunctionResponse() {
        ToolCall call = new ToolCall(CALL_ID, TOOL_NAME, Map.of("path", "."));

        JSONObject functionResponse = GeminiFlashMessage.toolError("permission denied", call)
                .toJson().getJSONArray("parts").getJSONObject(0).getJSONObject("functionResponse");

        assertEquals("permission denied",
                functionResponse.getJSONObject("response").getString("error"));
        assertEquals(CALL_ID, functionResponse.getString("id"));
        assertEquals(TOOL_NAME, functionResponse.getString("name"));
    }

    private JSONObject readFixture(String filename) throws IOException {
        return new JSONObject(Files.readString(Path.of(FIXTURE_DIRECTORY, filename)));
    }
}
