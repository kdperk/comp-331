package edu.comp331.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * A tool for getting information about files in the sandbox directory.
 * Will be called by command line arguments.
 */
public class GetFilesInfoTool implements AgentTool {

    @Override
    public String name() {
        return "GetFilesInfo";
    }

    @Override
    public String description() {
        return "Get information about files and folders in the specified directory. Must be within the sandbox directory.";
    }

    /**
     * Execute the tool with the specified sandbox-relative path. Prints file and
     * folder information to the console.
     * 
     * @param args Exactly one sandbox-relative directory path.
     * @throws IOException
     * @throws IllegalArgumentException
     */
    public String execute(boolean verbose, String... args) throws IllegalArgumentException, IOException {
        if (args == null || args.length != 1) {
            throw new IllegalArgumentException("Expected exactly one path argument.");
        }
        StringBuilder resultBuilder = new StringBuilder();
        String userPath = args[0];
        if (userPath == null || userPath.isBlank()) {
            throw new IllegalArgumentException("Path must not be null or blank.");
        }

        Path path = AgentTool.validatePath(userPath);

        if (!Files.isDirectory(path)) {
            throw new IllegalArgumentException("Path must be a directory.");
        }

        List<Path> files = new ArrayList<>(), directories = new ArrayList<>();

        resultBuilder.append("\n\tDirectory " + path.toString() + "\n");
        resultBuilder.append("Type" + " ".repeat(5) + "Size (bytes)" + " ".repeat(5) + "Name\n");
        resultBuilder.append("-".repeat(4) + " ".repeat(5) + "-".repeat(12) + " ".repeat(5) + "-".repeat(4) + "\n");

        try (Stream<Path> paths = Files.list((path))) {
            paths.forEach((val) -> {
                if (Files.isRegularFile(val)) {
                    long size = 0;
                    try {
                        size = Files.size(val);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                    files.add(val);
                    resultBuilder.append(String.format("%-4s" + " ".repeat(5), "F"));
                    resultBuilder.append(String.format("%-12d" + " ".repeat(5), size));
                    resultBuilder.append(String.format("%-50s\n", path.relativize(val)));
                } else if (Files.isDirectory(val)) {
                    directories.add(val);
                    resultBuilder.append(String.format("%-4s" + " ".repeat(5), "D"));
                    resultBuilder.append(String.format("%-12s" + " ".repeat(5), ""));
                    resultBuilder.append(String.format("%-50s\n", path.relativize(val)));
                }
            });

        } catch (IOException e) {
            throw e;
            // System.err.println("Error occurred while getting files info: " +
            // e.getMessage());
        }

        if (verbose) {
            System.out.println(resultBuilder.toString());
        }
        return resultBuilder.toString();
    }

}
