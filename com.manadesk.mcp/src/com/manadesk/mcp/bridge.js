/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *******************************************************************************/

// The program inside the Claude extension. Claude starts it with the workspace folder as its argument; it passes
// each message from its input to the running ManaDesk and writes the answer to its output. The port and key are
// read in the workspace for each message, so they can change. Only what Node includes may be used.
'use strict';
const fs = require('fs');
const http = require('http');
const path = require('path');
const readline = require('readline');

const workspace = process.argv[2];
const settings = path.join(workspace || '', 'mcp', 'mcp.properties');

function readSettings() {
	const result = {};
	for (const line of fs.readFileSync(settings, 'utf8').split(/\r?\n/)) {
		const match = /^(\w+)=(.*)$/.exec(line);
		if (match)
			result[match[1]] = match[2];
	}
	return result;
}

// the JSON-RPC error for a request; null for a notification, which gets no answer
function failure(message, reason) {
	let id;
	try {
		id = JSON.parse(message).id;
	} catch (e) {
		return null;
	}
	if (id === undefined || id === null)
		return null;
	return JSON.stringify({ jsonrpc: '2.0', id: id, error: { code: -32603, message: reason } });
}

function forward(message) {
	const closed = 'ManaDesk is not running with this workspace, or its MCP server is off';
	return new Promise((resolve) => {
		let config;
		try {
			config = readSettings();
		} catch (e) {
			resolve(failure(message, closed));
			return;
		}
		const body = Buffer.from(message, 'utf8');
		const request = http.request({
			host: '127.0.0.1',
			port: Number(config.port),
			path: '/mcp',
			method: 'POST',
			headers: {
				'Content-Type': 'application/json',
				'Accept': 'application/json, text/event-stream',
				'Authorization': 'Bearer ' + config.token,
				'Content-Length': body.length
			}
		}, (response) => {
			const chunks = [];
			response.on('data', (chunk) => chunks.push(chunk));
			response.on('end', () => {
				if (response.statusCode === 401)
					resolve(failure(message, 'ManaDesk refused the key: another workspace uses this port'));
				else
					resolve(Buffer.concat(chunks).toString('utf8'));
			});
		});
		request.on('error', () => resolve(failure(message, closed)));
		request.end(body);
	});
}

// one message at a time, so that the answers keep the order of the requests
let queue = Promise.resolve();
readline.createInterface({ input: process.stdin }).on('line', (line) => {
	if (!line.trim())
		return;
	queue = queue.then(() => forward(line)).then((answer) => {
		if (answer)
			process.stdout.write(answer + '\n');
	});
});
