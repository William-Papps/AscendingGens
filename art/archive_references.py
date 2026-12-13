"""Archive the owner's reference attachments without altering their pixels."""
from pathlib import Path
import hashlib, json, shutil

ROOT = Path(__file__).resolve().parents[1]
IDS = '''309ae323-4ab4-40c8-ba1a-5ba9427a70a0 64d514c9-aea7-441d-bfc9-8bbf1bc5f9bd a9b868ff-a890-4c68-8396-90b1e5d52504 3c19f7ce-1082-432a-b74c-f011f455bb04 87241bb0-cd9d-4fd3-ae4c-27fabf6becda 0b4c2f8b-8a03-4ff5-9265-07aee9c59a36 958a5dde-6111-492d-b1e8-90d9e43b5fec cd2ce9c8-710f-44a8-830f-9a1222979613 679bd5d9-cc94-4934-90bd-658136244b93 bc5577df-289e-4140-bd7e-033a780710f5 cc77ae86-f24f-40e1-93d3-6f883a6e66ee bac8eab7-8959-43d2-9e61-f0511b8fa57f ff1329a3-b2be-45fb-843d-40cc320e4f8a cadb3c5f-4ba7-484d-ba4a-02ae34a033b6 e19b23c5-3f12-44b4-a420-845aae0056cd 17d90e23-433d-4282-bb16-e041dab8c487 9163b173-329c-4cb4-bf24-d4fe72292d20 e4c5867d-7278-410e-b5dd-7a683e7cdb53 4d1a50e2-1c2a-46c4-8aa2-0e309ce32ba3 70255c16-f319-440e-9341-f25fdf1ae416 01cd97dc-3cd7-4b5b-ae4f-e8b52a44ed5a 6b330775-7ef2-4c73-9309-b7d713865de1 79a3a5c7-4e58-47c5-965e-3197a76f750b 6429c1ee-60cd-4c69-9d33-c31d56fd8838 a666f356-930c-4e14-ad5d-ea901960b50e'''.split()
NAMES = '''cultivation-robes divine-armour jade-tool-family spirit-weapons mountain-sanctuary alpine-temples cliffside-temple celestial-capital mountain-sanctuary-alt bamboo-courtyard temple-approach island-retreat autumn-pavilion jade-equipment samurai-equipment heavenly-equipment eastern-dragon golden-dragon phoenix celestial-formations lotus-sanctuary rune-icons illustrated-items crystal-generator companions'''.split()
manifest = []
for n, (uid, name) in enumerate(zip(IDS, NAMES), 1):
    category = ('equipment' if n in [1,2,3,4,14,15,16] else
                'architecture' if 5 <= n <= 13 or n == 21 else
                'creatures' if n in [17,18,19,25] else
                'effects' if n == 20 else 'icons-and-generators')
    source = Path.home() / 'AppData/Local/Temp' / f'codex-clipboard-{uid}.png'
    dest = ROOT / 'docs/references/art-direction' / category / f'{n:02}-{name}.png'
    dest.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(source, dest)
    digest = hashlib.sha256(source.read_bytes()).hexdigest()
    assert hashlib.sha256(dest.read_bytes()).hexdigest() == digest
    manifest.append(dict(image=n, file=dest.relative_to(ROOT).as_posix(), source=source.name, sha256=digest))
(ROOT / 'docs/references/art-direction/manifest.json').write_text(json.dumps(manifest, indent=2)+'\n')
print(f'Archived and hash-verified {len(manifest)} references.')
