// Shared: start the installed Blockbench with an isolated profile and drive it over Chromium's debugging protocol.
import fs from 'node:fs';
import path from 'node:path';
import { spawn } from 'node:child_process';

export const ROOT = path.resolve(path.dirname(new URL(import.meta.url).pathname.replace(/^\/(\w:)/, '$1')), '..', '..');
export const PROFILE = path.join(ROOT, 'run', 'blockbench-profile');
const BB = process.env.BLOCKBENCH_EXE
    || path.join(process.env.LOCALAPPDATA || '', 'Programs', 'Blockbench', 'Blockbench.exe');

/** Starts Blockbench and returns { evaluate(expr), close() }. permissions: plugin id -> allowed modules. */
export async function openBlockbench({ port = 9341, permissions = {} } = {}) {
    fs.mkdirSync(PROFILE, { recursive: true });
    const perms = {};
    for (const [id, mods] of Object.entries(permissions)) perms[id] = { allowed: Object.fromEntries(mods.map(m => [m, true])) };
    fs.writeFileSync(path.join(PROFILE, 'plugin_permissions.json'), JSON.stringify(perms));
    if (!fs.existsSync(BB)) throw new Error('Blockbench not found: ' + BB + ' (set BLOCKBENCH_EXE)');
    const app = spawn(BB, [`--remote-debugging-port=${port}`, '--userData', PROFILE], { stdio: 'ignore' });
    let page;
    for (let i = 0; i < 60 && !page; i++) {
        await new Promise(r => setTimeout(r, 1000));
        try {
            const list = await (await fetch(`http://127.0.0.1:${port}/json`)).json();
            page = list.find(p => p.type === 'page' && p.url.includes('index.html'));
        } catch { /* not up yet */ }
    }
    if (!page) { app.kill(); throw new Error('Blockbench did not open its debugging port'); }
    const ws = new WebSocket(page.webSocketDebuggerUrl);
    await new Promise(r => ws.onopen = r);
    let seq = 0;
    const pending = new Map();
    ws.onmessage = e => { const m = JSON.parse(e.data); if (m.id && pending.has(m.id)) { pending.get(m.id)(m); pending.delete(m.id); } };
    const evaluate = (expression) => new Promise((resolve, reject) => {
        const id = ++seq;
        pending.set(id, m => {
            const r = m.result || {};
            if (r.exceptionDetails) reject(new Error(JSON.stringify(r.exceptionDetails).slice(0, 3000)));
            else resolve(r.result && r.result.value);
        });
        ws.send(JSON.stringify({ id, method: 'Runtime.evaluate', params: { expression, awaitPromise: true, returnByValue: true } }));
    });
    for (let i = 0; i < 60; i++) {
        if (await evaluate(`typeof Codecs !== 'undefined' && typeof loadModelFile === 'function' && typeof Plugin === 'function'`)) break;
        await new Promise(r => setTimeout(r, 500));
    }
    const close = async () => {
        try { await evaluate('window.close()'); } catch { /* closing */ }
        await new Promise(r => setTimeout(r, 1500));
        try { app.kill(); } catch { /* gone */ }
    };
    return { evaluate, close };
}

/** JS (for evaluate) that closes all projects and opens a .bbmodel from its text, waiting until it is ready. */
export function openModelJs(file) {
    const content = fs.readFileSync(file, 'utf8');
    return `
        for (const p of [...ModelProject.all]) p.close(true);
        loadModelFile({ path: ${JSON.stringify(file)}, content: ${JSON.stringify(content)} });
        for (let i = 0; i < 100 && !(Project && Project.elements); i++) await new Promise(r => setTimeout(r, 100));
        await new Promise(r => setTimeout(r, 300));`;
}
