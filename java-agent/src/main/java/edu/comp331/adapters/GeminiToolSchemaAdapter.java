package edu.comp331.adapters;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Adapter for converting provider-neutral tool definitions to Gemini's
 * generateContent request shape.
 * This class is not meant to be instantiated; all methods are static.
 */
public final class GeminiToolSchemaAdapter implements SchemaAdapter {
    private static final Set<String> GEMINI_SCHEMA_FIELDS = Set.of(
            "type", "description", "enum", "items", "properties", "required", "nullable");
    private static final Set<String> JAVA_ENFORCED_FIELDS = Set.of(
            "minLength", "maxLength", "additionalProperties");
    private static final Set<String> GEMINI_TYPES = Set.of(
            "STRING", "INTEGER", "NUMBER", "BOOLEAN", "ARRAY", "OBJECT");

    private GeminiToolSchemaAdapter() {
    }

    /**
     * Loads the provider-neutral tool definitions and converts them to Gemini's
     * generateContent request shape.
     *
     * @return an array containing Gemini's tools declaration
     * @throws IOException if the schema resource cannot be read
     */
    public static JSONArray loadTools() throws IOException {
        JSONArray definitions;
        try (InputStream input = GeminiToolSchemaAdapter.class
                .getResourceAsStream("/agent-tools.json")) {
            if (input == null) {
                throw new IOException("Missing classpath resource: /agent-tools.json");
            }
            definitions = new JSONArray(
                    new String(input.readAllBytes(), StandardCharsets.UTF_8));
        }

        JSONArray declarations = new JSONArray();
        Set<String> names = new HashSet<>();

        for (int i = 0; i < definitions.length(); i++) {
            JSONObject definition = definitions.getJSONObject(i);
            String name = definition.getString("name");
            if (!name.matches("[A-Za-z_][A-Za-z0-9_.-]{0,63}")) {
                throw new IllegalArgumentException("Invalid Gemini function name: " + name);
            }
            if (!names.add(name)) {
                throw new IllegalArgumentException("Duplicate tool name: " + name);
            }

            JSONObject declaration = new JSONObject()
                    .put("name", name)
                    .put("description", definition.getString("description"));
            JSONObject parameters = convertSchema(definition.getJSONObject("parameters"));
            if (!hasNoParameters(parameters)) {
                declaration.put("parameters", parameters);
            }
            declarations.put(declaration);
        }

        return new JSONArray().put(
                new JSONObject().put("functionDeclarations", declarations));
    }

    /**
     * Helper function to determine if a schema has no parameters (i.e., is an empty
     * object).
     * 
     * @param schema the generic schema to check
     * @return true if the schema has no parameters, false otherwise
     */
    private static boolean hasNoParameters(JSONObject schema) {
        if (!"object".equalsIgnoreCase(schema.optString("type"))) {
            return false;
        }
        JSONObject properties = schema.optJSONObject("properties");
        JSONArray required = schema.optJSONArray("required");
        return (properties == null || properties.isEmpty())
                && (required == null || required.isEmpty());
    }

    /**
     * Helper function to convert specific schema fields to Gemini's generateContent
     * request shape.
     * 
     * @param schema the specific field to convert
     * @return JSONObject containing the converted schema
     * @throws IllegalArgumentException if the schema contains unsupported fields
     */
    private static JSONObject convertSchema(JSONObject schema) {
        for (String field : schema.keySet()) {
            if (!GEMINI_SCHEMA_FIELDS.contains(field)
                    && !JAVA_ENFORCED_FIELDS.contains(field)) {
                throw new IllegalArgumentException("Unsupported schema field: " + field);
            }
        }

        String type = schema.getString("type").toUpperCase(Locale.ROOT);
        if (!GEMINI_TYPES.contains(type)) {
            throw new IllegalArgumentException("Unsupported Gemini schema type: " + type);
        }

        JSONObject converted = new JSONObject().put("type", type);
        if (schema.has("description")) {
            converted.put("description", schema.getString("description"));
        }
        if (schema.has("enum")) {
            converted.put("enum", copyArray(schema.getJSONArray("enum")));
        }
        if (schema.has("required")) {
            converted.put("required", copyArray(schema.getJSONArray("required")));
        }
        if (schema.has("nullable")) {
            converted.put("nullable", schema.getBoolean("nullable"));
        }
        if (schema.has("items")) {
            converted.put("items", convertSchema(schema.getJSONObject("items")));
        }
        if (schema.has("properties")) {
            JSONObject properties = schema.getJSONObject("properties");
            JSONObject convertedProperties = new JSONObject();
            for (String name : properties.keySet()) {
                convertedProperties.put(name, convertSchema(properties.getJSONObject(name)));
            }
            converted.put("properties", convertedProperties);
        }
        return converted;
    }

    private static JSONArray copyArray(JSONArray source) {
        return new JSONArray(source.toString());
    }
}
