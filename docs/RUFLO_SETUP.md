# Ruflo setup for Kavya Live

Ruflo is a development-time agent orchestration framework. It is not an Android runtime dependency and must not be packaged into the APK.

## Repository configuration added
- `.mcp.json`: Ruflo MCP server for Claude Code.
- `.codex/config.toml`: Ruflo MCP server for Codex.
- `CLAUDE.md` and `AGENTS.md`: project-specific agent rules and definition of done.

Both MCP configurations launch the upstream npm CLI using:

```bash
npx -y ruflo@latest mcp start
```

## Complete the host-side initialization

Run from the repository root in a machine with Node.js 20+ and either Claude Code or Codex installed:

```bash
npx ruflo@latest init
```

Then restart the coding host so it loads the project MCP configuration. In Claude Code, start a Ruflo swarm and ask it to review the Android app, implement the next milestone, run Gradle tests/build, and report evidence. In Codex, ensure the `ruflo` MCP server is enabled and use its tools for the same workflow.

## Important limitation

The GitHub file-edit integration can commit the project configuration, but it cannot execute npm, initialize Ruflo's generated agent/skill/hook files, or launch a local MCP process. Therefore this commit configures Ruflo for compatible local coding hosts; it does not claim the Ruflo CLI has already been run or that a swarm is currently active.

Review the upstream project and its install instructions at https://github.com/ruvnet/ruflo before running the CLI. The MCP process executes third-party package code with the permissions of the local coding host.
