import argparse
import json
from pathlib import Path
import tempfile
import zipfile


DIMENSIONS = {
    "scp_093dimension": ("overworld", "#c5ba5d", True),
    "scp_106dimension": ("none", "#18251d", True),
    "scp_1499dimension": ("none", "#2d2d2d", False),
    "scp_2317dimension": ("none", "#fff5a6", False),
    "scp_860dimension": ("none", "#6787a2", True),
}


def migrate_dimension(data):
    dimension = data.pop("effects").removeprefix("scp_ultimate:")
    skybox, fog_color, foggy = DIMENSIONS[dimension]
    data["skybox"] = skybox
    data["timelines"] = "#minecraft:in_overworld"
    attributes = data["attributes"] = {
        "minecraft:gameplay/water_evaporates": data["ultrawarm"],
        "minecraft:gameplay/snow_golem_melts": data.pop("ultrawarm"),
        "minecraft:gameplay/piglins_zombify": not data.pop("piglin_safe"),
        "minecraft:gameplay/respawn_anchor_works": data.pop("respawn_anchor_works"),
        "minecraft:gameplay/can_start_raid": data.pop("has_raids"),
        "minecraft:gameplay/nether_portal_spawns_piglin": data.pop("natural"),
        "minecraft:visual/fog_color": fog_color,
    }
    if data.pop("bed_works"):
        attributes["minecraft:gameplay/bed_rule"] = {
            "can_set_spawn": "always",
            "can_sleep": "when_dark",
            "error_message": {"translate": "block.minecraft.bed.no_sleep"},
        }
    else:
        attributes["minecraft:gameplay/bed_rule"] = {
            "can_set_spawn": "never",
            "can_sleep": "never",
            "explodes": True,
        }
    if "cloud_height" in data:
        cloud_height = data.pop("cloud_height")
        # The Forge reference set the height in its client dimension effects.
        attributes["minecraft:visual/cloud_height"] = 142 if dimension == "scp_2317dimension" else cloud_height
        attributes["minecraft:visual/cloud_color"] = "#ccffffff"
    if skybox == "overworld":
        attributes["minecraft:visual/sky_color"] = "#78a7ff"
    if foggy:
        attributes["minecraft:visual/fog_start_distance"] = 5
        attributes["minecraft:visual/fog_end_distance"] = 48
    return data


def migrate_entry(name, payload):
    if name == "META-INF/neoforge.mods.toml":
        for old, new in ((b"[1.21.8]", b"[1.21.11]"), (b"[21.8.31,)", b"[21.11.48]")):
            if payload.count(old) != 1:
                raise ValueError(f"Expected dependency {old.decode()}")
            payload = payload.replace(old, new)
        return payload
    if name.startswith("data/scp_ultimate/dimension_type/") and name.endswith(".json"):
        return encode(migrate_dimension(json.loads(payload)))
    if name.startswith("data/scp_ultimate/dimension/") and name.endswith(".json"):
        data = json.loads(payload)
        settings = data["generator"]["settings"]
        if "noise_router" not in settings:
            return payload
        router = settings["noise_router"]
        noise = settings["noise"]
        # The old preliminary-surface scan used this density with a 0.390625 threshold.
        router["preliminary_surface_level"] = {
            "type": "minecraft:find_top_surface",
            "density": {
                "type": "minecraft:add",
                "argument1": -0.390625,
                "argument2": router.pop("initial_density_without_jaggedness"),
            },
            "upper_bound": noise["min_y"] + noise["height"],
            "lower_bound": noise["min_y"],
            "cell_height": noise["size_vertical"] * 4,
        }
        return encode(data)
    if name == "pack.mcmeta":
        metadata = json.loads(payload)
        pack = metadata["pack"]
        # NeoForge selects metadata per pack type when a mod declares no format.
        # The exact Minecraft and NeoForge dependencies constrain the JAR itself.
        del pack["pack_format"]
        return encode(metadata)
    return payload


def encode(data):
    return (json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode()


def main(argv=None):
    parser = argparse.ArgumentParser()
    parser.add_argument("class_migrated_input", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args(argv)
    source = args.class_migrated_input.resolve()
    output = args.output.resolve()
    if source == output or output.exists() and source.samefile(output):
        parser.error("Use a separate output path")
    with tempfile.NamedTemporaryFile(dir=output.parent, suffix=".jar", delete=False) as handle:
        staging = Path(handle.name)
    try:
        with zipfile.ZipFile(source) as jar, zipfile.ZipFile(staging, "w", zipfile.ZIP_DEFLATED) as result:
            for entry in jar.infolist():
                result.writestr(entry, migrate_entry(entry.filename, jar.read(entry)))
        staging.replace(output)
    finally:
        staging.unlink(missing_ok=True)


if __name__ == "__main__":
    main()
