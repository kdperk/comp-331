package edu.comp331;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import edu.comp331.tools.AgentTool;
import edu.comp331.tools.GetFileContentTool;
import edu.comp331.tools.GetFilesInfoTool;
import edu.comp331.tools.RunJavaTestsTool;
import edu.comp331.tools.WriteFileTool;

/**
 * A registry for managing and retrieving available tools.
 * Used to validate a requested tool call.
 */
public class ToolRegistry {

    // all available tools
    private static Map<String, AgentTool> tools = new HashMap<>(Map.ofEntries(
            Map.entry("get_files_info", new GetFilesInfoTool()),
            Map.entry("get_file_content", new GetFileContentTool()),
            Map.entry("write_file", new WriteFileTool()),
            Map.entry("run_java_tests", new RunJavaTestsTool())));

    private static Set<String> toolsRequiringApproval = Set.of("write_file", "delete_file", "run_java_tests");

    private ToolRegistry() {
        // Private constructor to prevent instantiation
    }

    public static AgentTool getTool(String toolName) {
        return tools.get(toolName);
    }

    /***
     * Checks if a tool call requires approval before execution.
     * 
     * @param toolCall The tool call to check.
     * @return true if the tool call requires approval, false otherwise.
     */
    public static boolean requiresApproval(ToolCall toolCall) {
        return requiresApproval(toolCall.getToolName());
    }

    /***
     * Checks if a tool call requires approval before execution.
     * 
     * @param toolName The tool name to check.
     * @return true if the tool call requires approval, false otherwise.
     */
    public static boolean requiresApproval(String toolName) {
        return toolsRequiringApproval.contains(toolName);
    }
}
