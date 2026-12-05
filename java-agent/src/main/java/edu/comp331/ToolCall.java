package edu.comp331;

public class ToolCall {
    private String toolName;
    private String[] args;

    public ToolCall(String toolName, String[] args) {
        this.toolName = toolName;
        this.args = args;
    }

    public String getToolName() {
        return toolName;
    }

    public String[] getArgs() {
        return args;
    }
}
