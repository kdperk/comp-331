package edu.comp331;

import io.github.cdimascio.dotenv.Dotenv;
import org.json.JSONArray;
import org.json.JSONObject;

import edu.comp331.adapters.GeminiToolSchemaAdapter;
import edu.comp331.connections.GeminiFlashConnection;
import edu.comp331.tools.AgentTool;
import edu.comp331.tools.GetFileContentTool;
import edu.comp331.tools.GetFilesInfoTool;
import edu.comp331.tools.RunJavaTestsTool;
import edu.comp331.tools.WriteFileTool;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

public class Main {

    public static final Path SANDBOX_BASE_DIR = Path.of("../sandbox-calculator").toAbsolutePath().normalize();
    public static final int MAX_ITERATIONS = 20;

    // list of current valid command line flags
    final private static Flag[] VALID_FLAGS = new Flag[] {
            new Flag("help", "h", "Show this help message"),
            new Flag("verbose", "v", "Enable verbose output"),
            new Flag("confirm-writes", "cw", "Prompt for confirmation before writing files"),
            new Flag("tool-demo", "td",
                    "Run a demo of the file tools (get_files_info, get_file_content, and write_file)"),
            new Flag("run-tests", "rt", "Run Maven tests in the sandbox directory")
    };

    /**
     * Print the available command-line flags.
     */
    private static void printFlags() {
        System.out.println("Usage: java -jar java-agent.jar [flags]");
        System.out.println("Usage: mvn exec:java -Dexec.args=\"[flags]\"");
        System.out.println("Flags:");
        for (Flag f : VALID_FLAGS) {
            System.out.printf("  --%s, -%s: %s%n", f.name(), f.shorthand(), f.description());
        }
    }

    /**
     * Print the help message.
     */
    private static void printHelp() {
        System.out.println(
                "\nThis program takes as a command line arguments a prompt and sends it to the Gemini API and prints the response.");
        System.out.println("You must set the GEMINI_API_KEY environment variable or add it to a .env file.\n");
        printFlags();
    }

    /**
     * Run a demo of the available tools.
     * 
     * @throws IOException
     * @throws IllegalArgumentException
     */
    private static void runToolDemo() throws IllegalArgumentException, IOException {
        System.out.println("Running tool demo...");
        GetFilesInfoTool info_tool = new GetFilesInfoTool();
        GetFileContentTool content_tool = new GetFileContentTool();
        WriteFileTool write_tool = new WriteFileTool(false);
        info_tool.execute(true, ".");
        content_tool.execute(true, "test.txt");
        write_tool.execute(true, "test.txt", "This is a test. " + new Date().toString());
        content_tool.execute(true, "test.txt");
    }

    /**
     * Main entry point for the program. Parses command line arguments, loads
     * environment variables, and sends a prompt to the Gemini API.
     * 
     * @param args optional flags and a required prompt. Order does not matter.
     * @throws Exception
     */
    public static void main(String[] args) throws Exception {

        HashMap<String, Flag> flagMap = new HashMap<>();
        for (Flag flag : VALID_FLAGS) {
            flagMap.put("-" + flag.shorthand(), flag);
            flagMap.put("--" + flag.name(), flag);
        }
        boolean verbose = false;
        boolean confirmWrites = false;
        String prompt = "";

        for (String arg : args) {
            if (arg.startsWith("-")) {
                Flag flag = flagMap.get(arg);
                if (flag == null) {
                    System.err.println("Unknown flag: " + arg);
                    System.exit(1);
                }
                if (flag.name().equals("help")) {
                    printHelp();
                    System.exit(0);
                }
                if (flag.name().equals("tool-demo")) {
                    runToolDemo();
                    System.exit(0);
                }
                if (flag.name().equals("run-tests")) {
                    System.out.println("Running Maven tests in the sandbox directory...");
                    RunJavaTestsTool runTestsTool = new RunJavaTestsTool();
                    runTestsTool.execute(verbose);
                    System.exit(0);
                }
                if (flag.name().equals("verbose")) {
                    verbose = true;
                }
                if (flag.name().equals("confirm-writes")) {
                    confirmWrites = true;
                }
            } else {
                if (prompt.isEmpty()) {
                    prompt = arg;
                } else {
                    System.out.println("Multiple prompts provided");
                    System.exit(0);
                }
            }
        }

        if (verbose) {
            System.out.println("Verbose mode enabled.");
            System.out.println("Working directory: " + System.getProperty("user.dir"));
            System.out.println("Loading environment variables...");
        }

        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMalformed()
                .ignoreIfMissing()
                .load();

        String apiKey = dotenv.get("GEMINI_API_KEY", System.getenv("GEMINI_API_KEY"));
        if (verbose) {
            System.out.println("Agent selected: gemini-3.8-flash");
            System.out.println("API key found: " + (apiKey != null && !apiKey.isBlank()));
        }

        if (apiKey == null || apiKey.isBlank()) {
            throw new RuntimeException("GEMINI_API_KEY was not found. Add it to .env or your environment.");
        }

        // String prompt = "In one paragraph, explain why clear requirements help
        // software teams build better systems.";

        if (verbose) {
            System.out.println("Sending prompt: \"" + prompt + "\"");
        }

        ModelResponse response = null;
        List<Message> history = new ArrayList<>();
        JSONArray geminiTools = GeminiToolSchemaAdapter.loadTools();

        for (int i = 0; i < MAX_ITERATIONS; ++i) {
            response = GeminiFlashConnection.sendPrompt(prompt, apiKey, verbose, geminiTools, history);

            history.add(response.asMessage());

            if (!response.hasToolCall()) {
                if (verbose) {
                    System.out.println("No tool call found in response. Stopping.");
                }
                break;
            }

            ToolCall call = response.getToolCall();
            if (Utils.requiresApproval(call) && !Utils.approvedByHuman(call)) {
                if (verbose) {
                    System.out.println("Tool call requires approval but was not approved. Skipping.");
                }
                history.add(Message.tool("Tool call requires approval but was not approved. Skipping."));
                continue;
            }

            AgentTool tool = ToolRegistry.getTool(call.getToolName());
            if (tool == null) {
                if (verbose) {
                    System.err.println("Unknown tool: " + call.getToolName());
                }
                history.add(Message.tool("Unknown tool: " + call.getToolName()));
                continue;
            }

            try {
                String result = tool.execute(verbose, call.getArgs());
                history.add(Message.tool(result));

            } catch (Exception e) {
                if (verbose) {
                    System.err.println("Error executing tool " + call.getToolName() + ": " + e.getMessage());
                    // e.printStackTrace();
                }
                history.add(Message.tool("Error executing tool " + call.getToolName() + ": " + e.getMessage()));
            }
        }

        System.out.println("\nGemini summary:");
        System.out.println(response.getText());
    }
}
