// Dev-only: connects N offline-mode bots to the LOCAL dev server and keeps them online, logging what they see.
// The bots don't play by themselves: the server-side harness (/agdev e2e ... multi|load) drives them through the
// plugin's real paths, exactly like the test client. Never point this at a server you don't own.
//
//   node dev/bots/bots.js <count> [prefix=Bot] [seconds=600] [host=127.0.0.1] [port=25580]
//   commands on stdin: "say <bot|all> <text>" (chat or /command), "quit <bot|all>"
//
// Output: one JSON line per event on stdout ({t, bot, ev, ...}); chat lines are kept short.
const mineflayer = require('mineflayer');
const readline = require('readline');

const [count = '1', prefix = 'Bot', seconds = '600', host = '127.0.0.1', port = '25580'] = process.argv.slice(2);
if (!['127.0.0.1', 'localhost'].includes(host)) { console.error('bots.js only connects to the local dev server'); process.exit(2); }
const n = Math.max(1, Math.min(200, parseInt(count, 10)));
const bots = new Map();
const log = (bot, ev, extra = {}) => process.stdout.write(JSON.stringify({ t: Date.now(), bot, ev, ...extra }) + '\n');

function spawnBot(i) {
  const name = `${prefix}${String(i).padStart(2, '0')}`;
  const bot = mineflayer.createBot({ host, port: parseInt(port, 10), username: name, auth: 'offline', version: '1.21.11',
    viewDistance: 'tiny', hideErrors: true, checkTimeoutInterval: 60_000 });
  bots.set(name, bot);
  bot.once('spawn', () => log(name, 'spawn'));
  bot.on('messagestr', (msg) => { if (msg && msg.trim()) log(name, 'chat', { msg: msg.slice(0, 200) }); });
  bot.on('kicked', (reason) => log(name, 'kicked', { reason: String(reason).slice(0, 200) }));
  bot.on('end', (reason) => { log(name, 'end', { reason: String(reason).slice(0, 100) }); bots.delete(name); });
  bot.on('error', (err) => log(name, 'error', { err: String(err).slice(0, 200) }));
}

// stagger joins (the server's login rate and our own CPU)
for (let i = 1; i <= n; i++) setTimeout(() => spawnBot(i), (i - 1) * 400);

readline.createInterface({ input: process.stdin }).on('line', (line) => {
  const [cmd, who, ...rest] = line.trim().split(' ');
  const targets = who === 'all' ? [...bots.values()] : [bots.get(who)].filter(Boolean);
  for (const b of targets) {
    if (cmd === 'say') b.chat(rest.join(' '));
    else if (cmd === 'quit') b.quit();
  }
});

setTimeout(() => { for (const b of bots.values()) b.quit(); setTimeout(() => process.exit(0), 2000); }, parseInt(seconds, 10) * 1000);
