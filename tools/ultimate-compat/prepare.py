import argparse
import os
from pathlib import Path
import subprocess
import sys
import tempfile


ASM_VERSION = "9.10.1"


def asm_classpath(cache):
    libraries = []
    for module in ("asm", "asm-commons", "asm-tree"):
        version = cache / module / ASM_VERSION
        candidates = sorted(version.glob(f"*/{module}-{ASM_VERSION}.jar"))
        if not candidates:
            raise FileNotFoundError(f"Missing ASM {module} {ASM_VERSION} under {version}")
        libraries.append(os.fspath(candidates[0]))
    return os.pathsep.join(libraries)


def prepare(args):
    sys.dont_write_bytecode = True
    from migrate_data import main as migrate_data

    directory = Path(__file__).resolve().parent
    javac = args.java_bin / "javac"
    java = args.java_bin / "java"
    asm = asm_classpath(args.asm_cache)
    for source in (args.input, args.target):
        if source.resolve() == args.output.resolve() or (
            args.output.exists() and args.output.samefile(source)
        ):
            raise ValueError(f"Output would overwrite input: {source}")
    with tempfile.TemporaryDirectory(prefix="ultimate-compat-") as work:
        work = Path(work)
        tool = work / "tool"
        runtime = work / "runtime"
        tool.mkdir()
        runtime.mkdir()
        intermediate = work / "classes.jar"
        subprocess.run(
            [javac, "--release", "21", "-proc:none", "-cp", args.target, "-d", runtime,
             *sorted((directory / "support-src").rglob("*.java"))],
            check=True,
        )
        subprocess.run(
            [javac, "--release", "21", "-proc:none", "-cp", asm, "-d", tool,
             *sorted(directory.glob("Ultimate*.java"))],
            check=True,
        )
        command = [java, "-Xmx1G"]
        if args.server_probe:
            command.append("-Dultimate.serverProbe=true")
        command.extend(["-cp", os.pathsep.join((os.fspath(tool), asm)), "UltimateMigration",
                        args.input, args.target, runtime, intermediate])
        subprocess.run(command, check=True)
        migrate_data([os.fspath(intermediate), os.fspath(args.output)])


def main():
    parser = argparse.ArgumentParser(description="Adapt the official local Ultimate NeoForge 1.21.8 JAR to 1.21.11.")
    parser.add_argument("input", type=Path)
    parser.add_argument("target", type=Path, help="NeoForge 21.11.48 game classes JAR merged with Minecraft")
    parser.add_argument("output", type=Path)
    parser.add_argument("--java-bin", required=True, type=Path, help="JDK 21 bin directory")
    parser.add_argument("--asm-cache", type=Path, default=(
        Path(os.getenv("GRADLE_USER_HOME", Path.home() / ".gradle")) /
        "caches" / "modules-2" / "files-2.1" / "org.ow2.asm"
    ))
    parser.add_argument("--server-probe", action="store_true", help=argparse.SUPPRESS)
    args = parser.parse_args()
    try:
        prepare(args)
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        print(error, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
