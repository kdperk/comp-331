package edu.comp331;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import edu.comp331.adapters.GeminiToolSchemaAdapter;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GeminiToolSchemaAdapterTest {

    @Test
    void convertsToolSchemasToGeminiDeclarations() throws IOException {
        JSONArray tools = GeminiToolSchemaAdapter.loadGeminiTools();

        assertEquals(1, tools.length());
        JSONArray declarations = tools.getJSONObject(0).getJSONArray("functionDeclarations");
        assertEquals(4, declarations.length());

        JSONObject getFilesInfo = findDeclaration(declarations, "get_files_info");
        JSONObject getFilesParameters = getFilesInfo.getJSONObject("parameters");
        assertEquals("OBJECT", getFilesParameters.getString("type"));
        assertEquals("STRING",
                getFilesParameters.getJSONObject("properties").getJSONObject("path")
                        .getString("type"));
        assertFalse(getFilesParameters.has("additionalProperties"));
        assertFalse(getFilesParameters.getJSONObject("properties")
                .getJSONObject("path").has("minLength"));

        JSONObject writeFile = findDeclaration(declarations, "write_file");
        JSONObject content = writeFile.getJSONObject("parameters")
                .getJSONObject("properties").getJSONObject("content");
        assertFalse(content.has("maxLength"));

        JSONObject runTests = findDeclaration(declarations, "run_java_tests");
        assertFalse(runTests.has("parameters"));
    }

    private JSONObject findDeclaration(JSONArray declarations, String name) {
        for (int i = 0; i < declarations.length(); i++) {
            JSONObject declaration = declarations.getJSONObject(i);
            if (name.equals(declaration.getString("name"))) {
                return declaration;
            }
        }
        throw new AssertionError("Missing Gemini function declaration: " + name);
    }
}
