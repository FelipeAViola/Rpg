"""Reconstrói duas capturas originais, verificando integridade antes de gravar."""
import hashlib
import json
from pathlib import Path

root = Path(__file__).resolve().parents[1]
source = root / "docs/capturas/originais"
for entry in json.loads((source / "manifest.json").read_text()):
    data = b"".join((source / name).read_bytes() for name in entry["partes"])
    if len(data) != entry["bytes"] or hashlib.sha256(data).hexdigest() != entry["sha256"]:
        raise SystemExit("Falha de integridade: " + entry["arquivo"])
    target = source.parent / entry["arquivo"]
    if target.exists() and target.read_bytes() != data:
        raise SystemExit("Arquivo diferente já existe: " + str(target))
    target.write_bytes(data)
    print("OK:", entry["arquivo"])
