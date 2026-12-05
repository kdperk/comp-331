package edu.comp331;

import java.util.HashMap;
import java.util.Map;

import edu.comp331.tools.AgentTool;
import edu.comp331.tools.GetFileContentTool;
import edu.comp331.tools.GetFilesInfoTool;
import edu.comp331.tools.RunJavaTestsTool;
import edu.comp331.tools.WriteFileTool;

public class ToolRegistry {

    private static Map<String, AgentTool> tools = new HashMap<>(Map.ofEntries(
            Map.entry("get_files_info", new GetFilesInfoTool()),
            Map.entry("get_file_content", new GetFileContentTool()),
            Map.entry("write_file", new WriteFileTool()),
            Map.entry("run_java_tests", new RunJavaTestsTool())));

    private ToolRegistry() {
        // Private constructor to prevent instantiation
    }

    public static AgentTool getTool(String toolName) {
        return tools.get(toolName);
    }
}
