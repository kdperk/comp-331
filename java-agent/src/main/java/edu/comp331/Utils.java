package edu.comp331;

import java.util.Set;

public class Utils {

    /***
     * Checks if a tool call requires approval before execution.
     * 
     * @param toolCall The tool call to check.
     * @return true if the tool call requires approval, false otherwise.
     */
    public static boolean requiresApproval(ToolCall toolCall) {
        // Define the tools that require approval before execution
        Set<String> toolsRequiringApproval = Set.of("write_file", "delete_file", "run_java_tests");

        return toolsRequiringApproval.contains(toolCall.getToolName());
    }

    /**
     * Checks if a tool call has been approved by a human.
     *
     * @param toolCall The tool call to check.
     * @return true if the tool call has been approved by a human, false otherwise.
     */
    public static boolean approvedByHuman(ToolCall toolCall) {
        // For nowl, assume that the user has approved the tool call.
        return true;
    }

}
