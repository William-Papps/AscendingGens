"""Re-zips resourcepack/pack into AscendingGens-Pack.zip and writes its SHA-1, without re-running every generator.

Use it after regenerating one part of the pack (for example `java resourcepack/icons/BoardGen.java resourcepack/pack .`).
build-pack.ps1 still rebuilds everything from scratch (it needs JDK 22+ for the Atlantis armour generator).

    py resourcepack/zip-pack.py

Entries are sorted, use forward slashes, and text files are stored with LF line endings (git may have checked them out
with CRLF), so the zip matches what build-pack.ps1 makes.
"""
import hashlib
import pathlib
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent
WORK = ROOT / "pack"
ZIP = ROOT / "AscendingGens-Pack.zip"
SHA = ROOT / "AscendingGens-Pack.sha1.txt"
TEXT = {".json", ".mcmeta", ".vsh", ".fsh", ".glsl", ".txt", ".properties"}

tmp = ZIP.with_suffix(".zip.part")
with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
    for path in sorted(p for p in WORK.rglob("*") if p.is_file()):
        data = path.read_bytes()
        if path.suffix.lower() in TEXT:
            data = data.replace(b"\r\n", b"\n")
        z.writestr(path.relative_to(WORK).as_posix(), data)
tmp.replace(ZIP)
sha = hashlib.sha1(ZIP.read_bytes()).hexdigest()
SHA.write_text(sha + "\n", encoding="ascii")
print(f"{ZIP.name}: {ZIP.stat().st_size / 1e6:.2f} MB, sha1 {sha}")
