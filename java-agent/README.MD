# -- Lab 5 Readme --

### Purpose
Define a multi-step loop a custom agent can follow to generate output.

### Definitions
- Iteration: One agent request for a tool call.
- Iteration Limit: 20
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
  - File writes: Require approval for each specific file write tool call. Show a diff for each proposed change prior to approval request.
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
