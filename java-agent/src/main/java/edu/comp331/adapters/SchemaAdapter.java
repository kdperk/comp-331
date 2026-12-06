package edu.comp331.adapters;

import java.io.IOException;

import org.json.JSONArray;

/**
 * Interface for adapting tool shemas from generic JSON format to specific tool
 * schema formats.
 */
public interface SchemaAdapter {

    public static JSONArray loadTools() throws IOException {
        return null;
    }
}
