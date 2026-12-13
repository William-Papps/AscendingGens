// Blockbench inspection screenshots: textured and untextured views of a model from fixed angles.
//
//   node tools/objcubed/bbview.mjs <out-dir> <model.bbmodel> [more.bbmodel ...]
//
// Writes <out-dir>/<model>-<angle>-<textured|solid>.png using Blockbench's own viewport renderer (the same view an
// artist sees). "solid" hides the textures so the geometry is judged on its own.
import fs from 'node:fs';
import path from 'node:path';
import { openBlockbench, openModelJs, ROOT } from './bbcdp.mjs';

// optional flags: --angles=a,b --modes=textured,solid (defaults: all five angles, both modes)
const flags = Object.fromEntries(process.argv.slice(2).filter(a => a.startsWith('--')).map(a => a.slice(2).split('=')));
const [outDir, ...models] = process.argv.slice(2).filter(a => !a.startsWith('--'));
if (!outDir || !models.length) { console.error('usage: node tools/objcubed/bbview.mjs <out-dir> <model.bbmodel>...'); process.exit(2); }
const ANGLES = flags.angles ? flags.angles.split(',') : ['isometric_right', 'isometric_left', 'north', 'south', 'east'];
const MODES = flags.modes ? flags.modes.split(',') : ['textured', 'solid'];
const bb = await openBlockbench({ port: 9342 });
let failed = 0;
try {
    fs.mkdirSync(path.resolve(ROOT, outDir), { recursive: true });
    for (const m of models) {
        const file = path.resolve(ROOT, m);
        const name = path.basename(file, '.bbmodel');
        const shots = await bb.evaluate(`(async () => {
            ${openModelJs(file)}
            const pv = Preview.selected;
            const out = {};
            for (const mode of ${JSON.stringify(MODES)}) {
                const vm = BarItems.view_mode;
                if (typeof vm.change === 'function') vm.change(mode); else { vm.set(mode); vm.onChange && vm.onChange(vm); }
                await new Promise(r => setTimeout(r, 200));
                for (const id of ${JSON.stringify(ANGLES)}) {
                    // front_right / front_left: the isometric presets seen from the front (+z, the side menus show)
                    let preset = DefaultCameraPresets.find(x => x.id == id.replace('front_', 'isometric_'));
                    if (id.startsWith('front_')) preset = Object.assign({}, preset, { id, position: [preset.position[0], preset.position[1], -preset.position[2]] });
                    pv.loadAnglePreset(preset);
                    await new Promise(r => setTimeout(r, 250));
                    out[id + '-' + mode] = await Promise.race([new Promise(r => pv.screenshot({}, r)), new Promise((_, j) => setTimeout(() => j(new Error('screenshot timed out: ' + id)), 15000))]);
                }
            }
            { const vm = BarItems.view_mode; if (typeof vm.change === 'function') vm.change('textured'); else vm.set('textured'); }
            return out;
        })()`);
        for (const [k, url] of Object.entries(shots)) {
            const f = path.resolve(ROOT, outDir, `${name}-${k}.png`);
            fs.writeFileSync(f, Buffer.from(String(url).split(',')[1], 'base64'));
        }
        console.log(`${name}: ${Object.keys(shots).length} views`);
    }
} catch (e) {
    failed = 1;
    console.error('view failed:', e.message);
} finally {
    await bb.close();
    process.exit(failed);
}
