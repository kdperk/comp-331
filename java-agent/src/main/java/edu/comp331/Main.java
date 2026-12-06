package edu.comp331;

import io.github.cdimascio.dotenv.Dotenv;
import org.json.JSONArray;
import org.json.JSONObject;

import edu.comp331.adapters.GeminiToolSchemaAdapter;
import edu.comp331.connections.GeminiFlashConnection;
import edu.comp331.messages.GeminiFlashMessage;
import edu.comp331.responses.GeminiFlashModelResponse;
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
    public static final int MAX_ITERATIONS = 5;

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

        if (verbose) {
            System.out.println("Sending prompt: \"" + prompt + "\"");
        }

        String mockRes = "{\r\n" + //
                "  \"candidates\": [{\r\n" + //
                "    \"finishMessage\": \"Model generated function call(s).\",\r\n" + //
                "    \"finishReason\": \"STOP\",\r\n" + //
                "    \"index\": 0,\r\n" + //
                "    \"content\": {\r\n" + //
                "      \"role\": \"model\",\r\n" + //
                "      \"parts\": [{\r\n" + //
                "        \"functionCall\": {\r\n" + //
                "          \"args\": {\"path\": \".\"},\r\n" + //
                "          \"name\": \"get_files_info\",\r\n" + //
                "          \"id\": \"call_12525331346249787120\"\r\n" + //
                "        },\r\n" + //
                "        \"thoughtSignature\": \"EukCCuYCAVjVB3sgTQGPSX7eupFnfWpLfagHsk9AgprA0sMpD6ASAamDbEDroKPKtQySFCLf6Efu1CtgVRGkHad+nvwiqCr8ObapITuzZjrHs3EldlR2F1p9NEqasadRaxXLQ4L0BbQAkzqzF3X/lp9FWIbDpPCakNC8uPptpP373ivvanIkhAjeD+lh9oEuXzkc26es10ztHYrNf2xLRfLMDo5NNuzYLsxqVj0EDM4F5iJg7HKGSzTrQjVVzfxOMxzPacEskrDHDLSHOgqlC4eyKVRCUG2ij8DP2sOdl5VrkSvMGYP4YFv/kOO0H6cb3Wvce+8/ooCxxBTEybHMLBEuy8uYVMQU2hWj5ZgQYZC7YRpuGEQKdGPd377WLqRX25UC9l90wvk4OxSNZu43VtUdv/6tge6Jt2UBDwqnKWZ1Zuw//E/Es1rUtCtIm5sxXIBhF3I9ggPPmuT2sJeOjWX88WlzswrR66YBbA==\"\r\n"
                + //
                "      }]\r\n" + //
                "    }\r\n" + //
                "  }],\r\n" + //
                "  \"modelVersion\": \"gemini-3.8-flash\",\r\n" + //
                "  \"usageMetadata\": {\r\n" + //
                "    \"candidatesTokenCount\": 18,\r\n" + //
                "    \"promptTokensDetails\": [{\r\n" + //
                "      \"modality\": \"TEXT\",\r\n" + //
                "      \"tokenCount\": 353\r\n" + //
                "    }],\r\n" + //
                "    \"thoughtsTokenCount\": 47,\r\n" + //
                "    \"totalTokenCount\": 418,\r\n" + //
                "    \"serviceTier\": \"standard\",\r\n" + //
                "    \"promptTokenCount\": 353\r\n" + //
                "  },\r\n" + //
                "  \"responseId\": \"hdgUa-KiJZ6l_uMPo5jSsAk\"\r\n" + //
                "}";
        /*
         * JSONObject json = new JSONObject(mockRes);
         * GeminiFlashModelResponse res = GeminiFlashModelResponse.fromJson(json);
         * ToolCall mockCall = res.getToolCall();
         * System.out.println(mockCall.toString());
         * GeminiFlashMessage mockMsg = res.asMessage();
         * System.out.println(mockMsg.toString());
         * AgentTool mockTool = ToolRegistry.getTool(mockCall.getToolName());
         * String toolResult = mockTool.execute(true, mockCall.getArgArray());
         * System.out.println(toolResult);
         * GeminiFlashMessage mockMsg2 = GeminiFlashMessage.toolResult(toolResult,
         * mockCall);
         * boolean b = Utils.promptForApproval(mockCall);
         * System.out.println(b ? "Approved" : "Not approved");
         * 
         * System.exit(0);
         */

        String instructions = "You have up to " + MAX_ITERATIONS
                + " turns to complete the task. Use only the provided tools, stay within the sandbox, and report blockers rather than repeating failed actions. A turn is defined as a response from you, regardless of if it contains plain text or a tool call.";
        GeminiFlashConnection connection = new GeminiFlashConnection(apiKey, verbose, instructions);
        GeminiFlashModelResponse response = null;
        List<GeminiFlashMessage> messages = new ArrayList<>(List.of(GeminiFlashMessage.user(prompt)));
        JSONArray geminiTools = GeminiToolSchemaAdapter.loadTools();

        int count = 0;
        int toolRequests = 0, toolExecutions = 0;
        for (int i = 0; i < MAX_ITERATIONS; ++i) {
            ++count;

            response = connection.sendPrompt(messages, geminiTools);

            messages.add(response.asMessage());

            if (!response.hasToolCall()) {
                if (verbose) {
                    System.out.println("No tool call found in response. Stopping.");
                }
                break;
            }

            ++toolRequests;
            ToolCall call = response.getToolCall();

            AgentTool tool = ToolRegistry.getTool(call.getToolName());
            if (tool == null) {
                if (verbose) {
                    System.err.println("Unknown tool: " + call.getToolName());
                }
                messages.add(GeminiFlashMessage.toolError("Unknown tool: " + call.getToolName(), call));
                continue;
            }

            if (ToolRegistry.requiresApproval(call)) {
                if (verbose) {
                    System.out.println("Tool call requires approval. Prompting user...");
                }
                if (!Utils.promptForApproval(call)) {
                    if (verbose) {
                        System.out.println("Tool call not approved. Skipping.");
                    }
                    messages.add(GeminiFlashMessage.toolError(
                            "Tool call requires approval but was not approved. Skipping.", call));
                    continue;
                }
            }

            try {
                String result = tool.execute(verbose, call.getArgArray());
                messages.add(GeminiFlashMessage.toolResult(result, call));
                ++toolExecutions;
            } catch (Exception e) {
                if (verbose) {
                    System.err.println("Error executing tool " + call.getToolName() + ": " + e.getMessage());
                    // e.printStackTrace();
                }
                messages.add(GeminiFlashMessage.toolError(
                        "Error executing tool " + call.getToolName() + ": " + e.getMessage(),
                        call));
            }
        }

        System.out.println("\nGemini summary: ");
        System.out.println("  Iterations: " + count);
        System.out.println("  Messages exchanged: " + messages.size());
        System.out.println(
                "  Tool calls made: " + toolRequests);
        System.out.println(
                "  Tool executions: " + toolExecutions);
        System.out.println("\n" + response.getText() + "\n");
    }
}
