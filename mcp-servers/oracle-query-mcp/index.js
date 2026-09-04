import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import oracledb from "oracledb";
import { z } from "zod";

oracledb.outFormat = oracledb.OUT_FORMAT_OBJECT;

async function withConnection(fn) {
	const connection = await oracledb.getConnection({
		user: process.env.ORACLE_USER,
		password: process.env.ORACLE_PASSWORD,
		connectString: process.env.ORACLE_CONNECT_STRING,
	});
	try {
		return await fn(connection);
	} finally {
		await connection.close();
	}
}

function assertReadOnly(sql) {
	const statement = sql.trim().replace(/;\s*$/, "");
	if (!/^select\b/i.test(statement)) {
		throw new Error("Only SELECT statements are allowed through this tool.");
	}
	return statement;
}

function textResult(value) {
	return { content: [{ type: "text", text: JSON.stringify(value, null, 2) }] };
}

function errorResult(error) {
	return { content: [{ type: "text", text: `Error: ${error.message}` }], isError: true };
}

const server = new McpServer({ name: "oracle-query-mcp", version: "1.0.0" });

server.registerTool(
	"query",
	{
		title: "Run a read-only SQL query",
		description: "Runs a single SELECT statement against the configured Oracle database and returns the rows as JSON.",
		inputSchema: { sql: z.string().describe("A SELECT statement, e.g. 'select * from orders'") },
	},
	async ({ sql }) => {
		try {
			const statement = assertReadOnly(sql);
			const rows = await withConnection(async (connection) => {
				const result = await connection.execute(statement, [], { maxRows: 200 });
				return result.rows;
			});
			return textResult(rows);
		} catch (error) {
			return errorResult(error);
		}
	}
);

server.registerTool(
	"list_tables",
	{
		title: "List tables",
		description: "Lists the table names owned by the connected Oracle user.",
		inputSchema: {},
	},
	async () => {
		try {
			const rows = await withConnection(async (connection) => {
				const result = await connection.execute("select table_name from user_tables order by table_name");
				return result.rows;
			});
			return textResult(rows);
		} catch (error) {
			return errorResult(error);
		}
	}
);

const transport = new StdioServerTransport();
await server.connect(transport);
