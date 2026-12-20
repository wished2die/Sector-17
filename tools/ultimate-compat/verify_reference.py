import argparse
import hashlib
import json
from pathlib import Path
import zipfile


def canonical(value):
    if isinstance(value, dict):
        result = {key: canonical(child) for key, child in value.items()}
        if result.get("function") == "set_count":
            result["function"] = "minecraft:set_count"
        if result.get("type") in ("forge:add_features", "forge:add_spawns", "forge:any"):
            result["type"] = result["type"].replace("forge:", "neoforge:", 1)
        return result
    if isinstance(value, list):
        return [canonical(child) for child in value]
    return value


def entries(path, digest):
    if hashlib.sha256(path.read_bytes()).hexdigest() != digest:
        raise ValueError(f"Unexpected reference hash for {path}")
    result = {"loot": {}, "biome": {}}
    with zipfile.ZipFile(path) as jar:
        for name in jar.namelist():
            if not name.startswith("data/scp_ultimate/") or not name.endswith(".json"):
                continue
            name_normalized = name.replace("/loot_tables/", "/loot_table/").replace("/forge/", "/neoforge/")
            if "/loot_table/" in name_normalized:
                result["loot"][name_normalized] = json.loads(jar.read(name))
            elif "/neoforge/biome_modifier/" in name_normalized:
                result["biome"][name_normalized] = json.loads(jar.read(name))
    return result


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("forge", type=Path)
    parser.add_argument("neoforge", type=Path)
    args = parser.parse_args()
    forge = entries(args.forge, "02dd9f6f24da0821405463aa1762102e51a16994c6fdfc0a3cbdec4626ebbed9")
    neo = entries(args.neoforge, "18f3b565bceb8af8043e37b5e7d68fb06b92e94016f28cc91cb9495be1c3b335")
    for kind in forge:
        original, candidate = forge[kind], neo[kind]
        changed = [name for name in sorted(original.keys() | candidate.keys())
                   if canonical(original.get(name)) != canonical(candidate.get(name))]
        raw_count = sum(original.get(name) != candidate.get(name) for name in original.keys() | candidate.keys())
        print(f"{kind}: Forge={len(original)}, NeoForge={len(candidate)}, raw differences={raw_count}, "
              f"normalized differences={len(changed)}")
        if changed:
            raise SystemExit("\n".join(changed))


if __name__ == "__main__":
    main()
