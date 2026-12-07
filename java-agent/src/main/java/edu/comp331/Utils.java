package edu.comp331;

public class Utils {

    /**
     * Prompts the user for approval of a tool call.
     *
     * @param toolCall the tool call to be approved
     * @return true if the user approves, false otherwise
     */
    public static boolean promptForApproval(ToolCall toolCall) {
        boolean isApproved = false;

        // Prompt the user for approval
        System.out.println(
                "Tool call requires approval: " + toolCall.getToolName() + " with arguments: " + toolCall.getArgs());
        System.out.print("Approve? (y/n): ");
        java.util.Scanner scanner = new java.util.Scanner(System.in);
        String input = scanner.nextLine();
        isApproved = "y".equalsIgnoreCase(input) || "yes".equalsIgnoreCase(input);
        scanner.close();

        return isApproved;
    }

}
