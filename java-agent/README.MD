# -- Lab 5 Readme --

### Purpose
Define a multi-step loop a custom agent can follow to generate output.

### Definitions
- Iteration: One model response, regardless if contents is plain-text or a tool call.
- Iteration Limit: Defined in Main
- Tool-Call: Request to run a defined Java tool that implement the AgentTool interface.
- Success: A result that satisfies the initial user request and is verified by tests, unless specifically directed otherwise.

### Pre-Loop
- Intake: Receive user's request and define the goal.

### Agent Loop Stages
- Model Request: Ask model for the next action(s), using the request and any prior results.
- Tool-Call Detection: Validate proposed tool calls, arguments, and target directories. 
  - Calls must use only available tools and match tool schema.
  - Tools must target files inside the sandbox.
  - Invalid calls should be rejected before execution.
- Approval: Pause for human approval when necessary:
  - File writes: Require approval for each specific file write tool call.
  - Running tests: Each loop iteration requires separate approval for running tests.
  - Other defined approval points. 
  - Stop action if approval is denied.
- Tool Execution: Execute the approved tool and capture the result or error.
- Evaluation: Give results to the model to evaluate against expected progress or final goal.
- Stop Check: 
  - Stop on achieving goal.
  - Stop on hitting iteration limit.
  - On error: Decide if error is the result of entering from an unrecoverable state (stop) or is correctable (continue). Do not retry the same failing action without meaningful change. If a next step cannot be found, ask user whether to try another approach or stop.
  - On denied requests: The requested action must not run. Either continue with a different approach, ask user how to proceed, or stop.
- Prepare: Format tool call results and/or errors, along with the overall goal, as input for next iteration of loop.

### Post-Loop
- Final Response: 
  - Report final progress towards overall goal. 
  - Summarize completed changes over iterations.
  - On success: Report on tests run and their results. Success requires passing all tests.
  - On failure: Report what caused the loop to end and any significant roadblocks.

### Human Oversight
- Tool calls requiring permission are registered in the ToolRegistry.
- No tool call with permission requirement can execute without permission.
- Any mention of optional confirm_write mode is nonfunctional. Agent always operates in confirm-write mode.
- Approval is granted via console prompt.

### Limitations
- Some remaining security risks:
  - Though sandbox escape via symlinks is now prevented, escape through hard links is still possible. 
  - Possible sensitive file disclosure with no whitelist or blacklist.
  - Asynchronous path checking allows files to be modified between their validation and being opened.
- Gemini model responses can only handle local tool calls and plain text. Any other model requests (URLs, server tools, binary data, etc.) will be ignored.
- Tool argument extraction is currently more or less hard-coded for current tools. Future expansion would require some kind of intelligent, flexible extraction.
- Needs better logic for stopping the loop where the final model message is a tool request. Either deny the request, or give one final chance to analyze the results but not allow another request. 

### Design Goals
- Modularity - Significant effort was put into making this as modular as possible.
  - Schemas, API connections, messages, and responses all implement generic interfaces (or have adapters) that could allow this agent to work with different models.
  - API connections
    - Take an API key, verbose mode flag, and optional initial instructions (i.e. 'You are a developer. Make good code.').
    - Contains a sendPrompt() method that takes a list of messages (newest message is the prompt or user resposne) and optional tool set. A proper JSON body is constructed from these to match the API requirement.
  - Responses are created from the returned JSON body.
  - Messages can represent user prompts, model responses (including tool calls), and user responses (including tool responses). A model message is basically a subset of a model response, discarding data not necessary for reconstruction when sending the message history.
- API conformation - JSON objects sent to Gemini should fully conform to the API spec.
- Use as a jumping off point (in terms of knowledge or actual code) for the group project.

### Tools
- Generic JSON schema found in agent-tools.json in /resources
- ToolRegistry validates tool requests and determines whether a request requires human permission.

### Struggles
- Project scope creep. I don't know if I went way out of scope for this, or didn't implement enough in previous labs because I didn't fully know what we were doing, but the scope of this lab very disproportionate to all the previous ones.
- Gemini getting hammered. Couldn't do anything about this one. It was down for me for much of the weekend.
- Token use. When Gemini finally became available, I blew through available tokens in just a few rounds of testing. I don't know if the free tier is not meant for sending entire message histories, but I got very little use out of it. I'm not sure that, even with a fresh token count, the agent would be able to complete a task requiring 10 full iterations. I effectively ran out of ways to test it end-to-end quickly.

### Setup Instructions
- MAX_ITERATIONS is configurable at the top of Main.java (default 5).
- Confirm write mode is currently always enabled.
- Should be run with the current directory structure and naming intact. i.e. the sandbox directory and working directory share the same parent directory
- Gemini API should be saved in .env file (GEMINI_API_KEY=xxx) in root project directory
- Example execution from Powershell, verbose mode enabled:
```powershell
mvn exec:java "-Dexec.args=-v 'Can you display the contents of the base sandbox directory using the allowed tools?'"
```

### Copilot Usage
- For this project, a lot of Copilot usage was as a sounding board for ideas, getting API specs, showing expected JSON formats, etc. 
- Helped refine the initial agent loop displayed earlier in this document. Took my initial ideas and advised me to be more specific in some cases, and add clear constraints in others. 
- Revised my initial tests for the minimal framework of app.
- Fully created tests focused on testing importing and exporting of JSON files based on the correctly formatted .json files I provided (which it validated against the API spec).
- Helped track down the last few bugs where I didn't parse/export the JSON properly.
- Identified a few areas of ambiguity, in either the API spec or in my design decions:
  - In a Gemini response, a 'text' part and a 'functionCall' part are both not allowed to exist.
  - A thoughtSignature can exist for parts other than 'functionCall' even though examples don't ever specifically show it.
  - The potential order of tool arguments as they arrive by JSON and are passed to the tool execution


### Maven Testing Output
```
 mvntest                                                                                                                                                                                               
[INFO] Scanning for projects...
[INFO] 
[INFO] -----------------------< edu.comp331:java-agent >-----------------------
[INFO] 
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running edu.comp331.connections.GeminiFlashConnectionTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.029 s -- in edu.comp331.connections.GeminiFlashConnectionTest
[INFO] Running edu.comp331.GeminiToolSchemaAdapterTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.003 s -- in edu.comp331.GeminiToolSchemaAdapterTest
[INFO] Running edu.comp331.messages.GeminiFlashMessageTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.009 s -- in edu.comp331.messages.GeminiFlashMessageTest
[INFO] Running edu.comp331.responses.GeminiFlashModelResponseTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.007 s -- in edu.comp331.responses.GeminiFlashModelResponseTest
[INFO] Running edu.comp331.ToolCallRegistryTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.034 s -- in edu.comp331.ToolCallRegistryTest
[INFO] Running edu.comp331.ToolTest
[INFO] Tests run: 10, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.022 s -- in edu.comp331.ToolTest
[INFO] 
[INFO] Results:
[INFO] 
[INFO] Tests run: 31, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  1.084 s
[INFO] Finished at: 2026-12-06T22:52:01-05:00
[INFO] ------------------------------------------------------------------------
```
