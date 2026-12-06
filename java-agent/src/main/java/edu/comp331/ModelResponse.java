package edu.comp331;

public class ModelResponse {
    private String text;
    private ToolCall toolCall;

    public ModelResponse(String text, ToolCall toolCall) {
        this.text = text;
        this.toolCall = toolCall;
    }

    public String getText() {
        return text;
    }

    public ToolCall getToolCall() {
        return toolCall;
    }

    public Message asMessage() {
        StringBuilder sb = new StringBuilder();
        if (text != null) {
            sb.append(text);
        }
        if (toolCall != null) {
            sb.append("\nTool Call: ")
                    .append(toolCall.getToolName())
                    .append(" ")
                    .append(String.join(", ", toolCall.getArgs()));
        }
        return Message.model(sb.toString());
    }

    public boolean hasToolCall() {
        return toolCall != null;
    }
}
