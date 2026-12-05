package edu.comp331;

public class ModelResponse {
    private String response;
    private ToolCall toolCall;

    public ModelResponse(String response) {
        this.response = response;
        this.toolCall = extractToolCall(response);
    }

    public String getResponse() {
        return response;
    }

    public ToolCall getToolCall() {
        return toolCall;
    }

    public boolean hasToolCall() {
        return toolCall != null;
    }

    private ToolCall extractToolCall(String response) {
        // Extract the tool call from the response string
        // Assuming the tool call is in the format [toolName, arg1, arg2, ...]
        int startIndex = response.indexOf('[');
        int endIndex = response.lastIndexOf(']');
        if (startIndex != -1 && endIndex != -1 && startIndex < endIndex) {
            String toolCallString = response.substring(startIndex + 1, endIndex);
            String[] parts = toolCallString.split(", ");
            if (parts.length >= 2) {
                String toolName = parts[0];
                String[] args = new String[parts.length - 1];
                System.arraycopy(parts, 1, args, 0, args.length);
                return new ToolCall(toolName, args);
            } else if (parts.length == 1) {
                String toolName = parts[0];
                return new ToolCall(toolName, new String[0]);
            }
        }
        return null;
    }
}
