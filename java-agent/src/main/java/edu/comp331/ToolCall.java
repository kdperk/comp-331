package edu.comp331;

import java.util.Map;

/**
 * Represents a requested tool call from the model with tool name and arguments.
 * Note: this is not necessarily a valid or allowed tool call. It is a request.
 */
public class ToolCall {
    private String id; // tool call id provided by model
    private String toolName;
    private Map<String, String> args;

    public ToolCall(String id, String toolName, Map<String, String> args) {
        this.id = id;
        this.toolName = toolName;
        this.args = args;
    }

    public String getId() {
        return id;
    }

    public String getToolName() {
        return toolName;
    }

    public Map<String, String> getArgs() {
        return args;
    }

    /**
     * Returns the arguments as an array of strings.
     * The array is ordered as [path, content] if both are present.
     *
     * @return the arguments as a string array
     */
    public String[] getArgArray() {
        String[] argArray = new String[args.size()];
        if (args.containsKey("path")) {
            argArray[0] = args.get("path");
        }
        if (args.containsKey("content")) {
            argArray[1] = args.get("content");
        }
        return argArray;
    }

    public String toString() {
        return "ToolCall{id='" + id + "', toolName='" + toolName + "', args=" + args + "}";
    }
}
