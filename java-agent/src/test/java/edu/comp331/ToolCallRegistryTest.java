package edu.comp331;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.comp331.tools.AgentTool;

class ToolCallRegistryTest {

    private final Path sandbox = Main.SANDBOX_BASE_DIR;
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private PrintStream originalOut;
    private Path fixture;
    private Path writtenFile;

    @BeforeEach
    void setUp() throws IOException {
        originalOut = System.out;
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
        fixture = Files.createTempFile(sandbox, "tool-call-test-", ".txt");
        Files.writeString(fixture, "fixture content");
    }

    @AfterEach
    void tearDown() throws IOException {
        System.setOut(originalOut);
        Files.deleteIfExists(fixture);
        if (writtenFile != null) {
            Files.deleteIfExists(writtenFile);
        }
    }

    @Test
    void getFileContentCallResolvesThroughRegistryAndPrintsResult() throws IOException {
        ToolCall call = toolCall("get_file_content", Map.of("path", relativePath(fixture)));

        String result = registeredTool(call).execute(true, call.getArgArray());

        assertTrue(result.contains("fixture content"));
        assertTrue(result.contains(fixture.getFileName().toString()));
        assertTrue(stdout().contains("fixture content"));
        assertTrue(stdout().contains(fixture.getFileName().toString()));
    }

    @Test
    void getFileContentCallPropagatesMissingFileFailure() {
        ToolCall call = toolCall("get_file_content", Map.of("path", "missing-tool-call-file.txt"));

        assertThrows(NoSuchFileException.class,
                () -> registeredTool(call).execute(true, call.getArgArray()));
    }

    @Test
    void getFilesInfoCallListsSandboxFixture() throws IOException {
        ToolCall call = toolCall("get_files_info", Map.of("path", "."));

        String result = registeredTool(call).execute(true, call.getArgArray());

        assertTrue(result.contains(fixture.getFileName().toString()));
        assertTrue(stdout().contains(fixture.getFileName().toString()));
    }

    @Test
    void writeFileCallCreatesAndReplacesFile() throws IOException {
        writtenFile = Files.createTempFile(sandbox, "tool-call-write-", ".txt");
        Files.delete(writtenFile);
        ToolCall createCall = toolCall("write_file",
                Map.of("path", relativePath(writtenFile), "content", "new content"));

        String createResult = registeredTool(createCall).execute(true, createCall.getArgArray());

        assertEquals("new content", Files.readString(writtenFile));
        assertTrue(createResult.contains("Successfully wrote data"));
        assertTrue(stdout().contains("Successfully wrote data"));

        output.reset();
        ToolCall replaceCall = toolCall("write_file",
                Map.of("path", relativePath(writtenFile), "content", "replacement content"));

        registeredTool(replaceCall).execute(true, replaceCall.getArgArray());

        assertEquals("replacement content", Files.readString(writtenFile));
        assertTrue(stdout().contains("Successfully wrote data"));
    }

    @Test
    void registryResolvesAvailableToolsAndApprovalRequirements() {
        assertNotNull(ToolRegistry.getTool("get_file_content"));
        assertNotNull(ToolRegistry.getTool("get_files_info"));
        assertNotNull(ToolRegistry.getTool("write_file"));
        assertNotNull(ToolRegistry.getTool("run_java_tests"));
        assertNull(ToolRegistry.getTool("unknown_tool"));

        assertFalse(ToolRegistry.requiresApproval(
                toolCall("get_file_content", Map.of("path", "fixture.txt"))));
        assertTrue(ToolRegistry.requiresApproval(
                toolCall("write_file", Map.of("path", "fixture.txt", "content", "data"))));
        assertTrue(ToolRegistry.requiresApproval(
                toolCall("run_java_tests", Map.of())));
    }

    private ToolCall toolCall(String name, Map<String, String> args) {
        return new ToolCall("registry-test-call", name, args);
    }

    private AgentTool registeredTool(ToolCall call) {
        AgentTool tool = ToolRegistry.getTool(call.getToolName());
        assertNotNull(tool, "Expected a registered tool named " + call.getToolName());
        return tool;
    }

    private String relativePath(Path path) {
        return sandbox.relativize(path).toString();
    }

    private String stdout() {
        return output.toString(StandardCharsets.UTF_8);
    }
}
