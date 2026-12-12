# Phase 24B: Resource pack fix

## What was wrong
The pack itself is fine. I checked the zip: all 3,955 files are valid and its SHA-1 is `cb753bddfed00cd35c3d7becba96e029a019578e`.

When **every** custom texture disappears at once, the client has almost always refused the whole pack. That happens when the SHA-1 in `config.yml` doesn't match the file at `resource-pack.url`.

On mc-packs.net every upload gets a **new link** with the hash in it (`.../pack/<sha1>.zip`). If only the SHA-1 or only the URL was changed after the last upload, the two don't match, and nobody gets any textures.

## The fix
- **On every start,** the plugin now downloads the pack from `resource-pack.url` and works out its real SHA-1.
- **If it doesn't match `config.yml`,** the server sends the real hash, so players get their textures anyway. It also tells admins in chat and the console exactly what to change.
- **It also catches:**
  - a dead link;
  - a link to a web page instead of the zip;
  - `resource-pack.enabled: false`;
  - an empty URL.
- **New admin command `/abyss pack`:** checks the pack, says what's wrong, and sends it again to everyone online.
- **If a player's pack fails to load,** they're told to rejoin, and online admins are told to run `/abyss pack`.

## What to do
1. **Upload** `resourcepack/AbyssalGens-Pack.zip` to mc-packs.net and copy the **new download link**.
2. **In `plugins/AbyssalGens/config.yml`,** set both:
   ```yaml
   resource-pack:
     enabled: true
     url: "<the new download link>"
     sha1: "cb753bddfed00cd35c3d7becba96e029a019578e"
   ```
3. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
4. **Check it:** run `/abyss pack`. It should say **"The pack is OK"**. If it reports a problem, it says what to fix.
5. **Rejoin** and accept the pack. If you clicked "No" before, go to **Multiplayer → Edit (your server) → Server Resource Packs: Enabled**.
