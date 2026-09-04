# oracle-query MCP server

Gives Claude Code two read-only tools against an Oracle database:
- `list_tables` — lists tables owned by the connected user
- `query` — runs a single `SELECT` statement

## Setup (each teammate does this once after cloning)

1. Install dependencies:
   ```
   cd mcp-servers/oracle-query-mcp
   npm install
   ```
2. Set your own Oracle credentials as environment variables before launching Claude Code (do **not** commit real credentials):
   ```
   ORACLE_USER=SYSTEM
   ORACLE_PASSWORD=your_password
   ORACLE_CONNECT_STRING=localhost:1521/xe
   ```
   On Windows PowerShell, for the current session:
   ```
   $env:ORACLE_USER = "SYSTEM"
   $env:ORACLE_PASSWORD = "your_password"
   $env:ORACLE_CONNECT_STRING = "localhost:1521/xe"
   ```
3. Open the project in Claude Code. It will detect `.mcp.json` at the project root and prompt to enable the `oracle-query` server.
