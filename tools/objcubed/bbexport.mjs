// AscendingGens: automated Blockbench -> resource pack export (obj^3 armour / items).
//
//   node tools/objcubed/bbexport.mjs <job.json>
//
// Starts the installed Blockbench desktop app with an isolated profile
// (run/blockbench-profile) and Chromium's remote-debugging port, loads the
// vendored obj^3 plugin (tools/objcubed/upstream/objcubed.js, MIT) with file
// access granted in that profile only, opens each .bbmodel, runs the real
// obj^3 exporter (the same code as its Export dialog) and quits. No dialogs,
// no clicks. The user's own Blockbench profile and plugins are never touched.
//
// job.json:
// {
//   "packDir": "build/objcubed-out",          // resource pack root the exporter writes into
//   "models": [
//     { "bbmodel": "art/models/divine_ascendant_1.bbmodel",
//       "name": "divine_ascendant_1",          // asset name (equipment ids: minecraft:<name>_<piece>)
//       "pieces": ["helmet", "chestplate", "leggings", "boots"],
//       "cfg": { }                             // optional overrides of the obj^3 export settings
//     }
//   ]
// }
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { spawn } from 'node:child_process';

const ROOT = path.resolve(path.dirname(new URL(import.meta.url).pathname.replace(/^\/(\w:)/, '$1')), '..', '..');
const PLUGIN = path.join(ROOT, 'tools', 'objcubed', 'upstream', 'objcubed.js');
const PROFILE = path.join(ROOT, 'run', 'blockbench-profile');
const PORT = 9341;
const BB = process.env.BLOCKBENCH_EXE
    || path.join(process.env.LOCALAPPDATA || '', 'Programs', 'Blockbench', 'Blockbench.exe');

const jobPath = process.argv[2];
if (!jobPath) { console.error('usage: node tools/objcubed/bbexport.mjs <job.json>'); process.exit(2); }
const job = JSON.parse(fs.readFileSync(jobPath, 'utf8'));
const packDir = path.resolve(ROOT, job.packDir || 'build/objcubed-out');

// ---- isolated profile with file access for the obj^3 plugin only
fs.mkdirSync(PROFILE, { recursive: true });
fs.writeFileSync(path.join(PROFILE, 'plugin_permissions.json'),
    JSON.stringify({ objcubed: { allowed: { fs: true } } }));

// ---- start Blockbench
if (!fs.existsSync(BB)) { console.error('Blockbench not found: ' + BB + ' (set BLOCKBENCH_EXE)'); process.exit(2); }
const app = spawn(BB, [`--remote-debugging-port=${PORT}`, '--userData', PROFILE], { stdio: 'ignore', detached: false });
let page;
for (let i = 0; i < 60 && !page; i++) {
    await new Promise(r => setTimeout(r, 1000));
    try {
        const list = await (await fetch(`http://127.0.0.1:${PORT}/json`)).json();
        page = list.find(p => p.type === 'page' && p.url.includes('index.html'));
    } catch { /* not up yet */ }
}
if (!page) { console.error('Blockbench did not open its debugging port'); app.kill(); process.exit(1); }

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

// Blockbench finishes starting after the page loads: wait for its globals
for (let i = 0; i < 60; i++) {
    if (await evaluate(`typeof Codecs !== 'undefined' && typeof loadModelFile === 'function' && typeof Plugin === 'function'`)) break;
    await new Promise(r => setTimeout(r, 500));
}

// The export settings obj^3's dialog would send, with neutral display transforms.
function exportConfig(model) {
    const ident = () => ({ rotation: [0, 0, 0], translation: [0, 0, 0], scale: [1, 1, 1] });
    const slots = {};
    for (const s of ['thirdperson_righthand', 'thirdperson_lefthand', 'firstperson_righthand', 'firstperson_lefthand',
        'head', 'gui', 'ground', 'fixed', 'on_shelf']) slots[s] = ident();
    slots.gui.pivot = [0, 0, 0];
    return {
        texIndex: 0, useAtlas: true, atlasTexIndices: null, texAnimEnabled: false, texFrametime: 1, texFade: false,
        scale: 1, offset: [0, 0, 0],
        animationEnabled: false, animationIndex: 0, animFps: 20, animStart: 0, animEnd: 0, duration: 0,
        easing: 1, interpolation: 1, colorbehavior: ['direct', 'direct', 'direct'], autorotate: 1, autoplay: true,
        flipuv: false, noshadow: false, nopow: false, filterArmature: false, visibility: 7,
        generateDatapack: false, datapackNamespace: 'objcubed', datapackAnimId: 'anim', datapackTargetType: 'equipment',
        datapackEquipSlot: 'mainhand', datapackOutputDir: '',
        resourcePackDir: packDir, baseItem: 'leather_chestplate', cmdName: model.name,
        exportAsEquipment: (model.pieces || []).length > 0, equipmentSlot: 'chest', selectedPieces: model.pieces || [],
        displaySlots: slots,
        ...(model.cfg || {}),
    };
}

let failed = 0;
try {
    await evaluate(`new Plugin().loadFromFile({path: ${JSON.stringify(PLUGIN)}, name: ${JSON.stringify(PLUGIN)}, content: ''}, false)`);
    for (let i = 0; i < 40; i++) {
        if (await evaluate(`typeof window.ObjCubedHeadless === 'object'`)) break;
        await new Promise(r => setTimeout(r, 250));
    }
    if (!await evaluate(`typeof window.ObjCubedHeadless === 'object'`)) throw new Error('obj^3 plugin did not load');
    fs.mkdirSync(packDir, { recursive: true });
    for (const model of job.models) {
        const file = path.resolve(ROOT, model.bbmodel);
        const content = fs.readFileSync(file, 'utf8');
        const cfg = exportConfig(model);
        // atlas: every texture of the model
        const result = await evaluate(`(async () => {
            for (const p of [...ModelProject.all]) p.close(true);
            loadModelFile({ path: ${JSON.stringify(file)}, content: ${JSON.stringify(content)} });
            for (let i = 0; i < 100 && !(Project && Project.elements); i++) await new Promise(r => setTimeout(r, 100));
            Project.name = ${JSON.stringify(model.name)};
            // body-part tags (the .bbmodel "objcubed" field): applied explicitly so the export never races the
            // plugin's deferred re-apply; without them parts anchor at their bounding box instead of the joint
            await new Promise(r => setTimeout(r, 50));
            const tagged = JSON.parse(${JSON.stringify(content)}).objcubed;
            if (tagged && tagged.bodyPartTags) window.ObjCubedHeadless.applyBodyPartTags(tagged.bodyPartTags);
            const tagCount = Group.all.filter(g => typeof g.objcubed_body_part === 'number' && g.objcubed_body_part >= 0).length;
            const cfg = ${JSON.stringify(cfg)};
            if (cfg.atlasTexIndices === null) cfg.atlasTexIndices = Texture.all.map((t, i) => i);
            const log = [];
            const warn = console.warn;
            await window.ObjCubedHeadless.runExport(cfg, m => log.push(String(m)));
            const out = { elements: Project.elements.length, textures: Texture.all.length, taggedGroups: tagCount, log: log.slice(-3) };
            Project.close(true);
            return out;
        })()`);
        console.log(`${model.name}: ${JSON.stringify(result)}`);
    }
} catch (e) {
    failed = 1;
    console.error('export failed:', e.message);
} finally {
    try { await evaluate('window.close()'); } catch { /* closing */ }
    setTimeout(() => { try { app.kill(); } catch { } process.exit(failed); }, 1500);
}
