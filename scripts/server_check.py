"""Headless self test of one module: python scripts/server_check.py neoforge-26.3 [--mods modjs]

Runs `gradlew runServer -PdevTools` on 127.0.0.1:8780 with MOD_SELFTEST set, through the shared Gradle slot wrapper when it
is installed, and passes when the server prints `SELFTEST DONE failures=0`. The log is kept in <module>/run/selftest.log.
"""
import os
import pathlib
import shutil
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent


def main():
    module = ROOT / sys.argv[1]
    run = module / "run"
    run.mkdir(exist_ok=True)
    (run / "eula.txt").write_text("eula=true\n", encoding="utf-8")
    (run / "server.properties").write_text(
        "server-ip=127.0.0.1\nserver-port=8780\nlevel-type=minecraft\\:flat\ngenerate-structures=false\n"
        "generator-settings={\"layers\"\\:[{\"block\"\\:\"minecraft\\:bedrock\",\"height\"\\:1},{\"block\"\\:\"minecraft\\:grass_block\",\"height\"\\:1}],\"biome\"\\:\"minecraft\\:plains\"}\n"
        "spawn-protection=0\nmax-tick-time=-1\nview-distance=6\nsimulation-distance=6\n", encoding="utf-8")
    shutil.rmtree(run / "world", ignore_errors=True)
    command = ["./gradlew", "runServer", "-PdevTools", "--no-daemon", "--console=plain"]
    if "--mods" in sys.argv:
        command.append("-PdevMods=" + sys.argv[sys.argv.index("--mods") + 1])
    slot = pathlib.Path.home() / ".claude" / "tools" / "gradle-slot.sh"
    if slot.exists():
        command = ["bash", slot.as_posix()] + command
    else:
        command = ["bash"] + command
    bash = shutil.which("bash") or "bash"
    command[0] = bash
    log = run / "selftest.log"
    with log.open("w", encoding="utf-8", errors="replace") as out:
        try:
            subprocess.run(command, cwd=module, env={**os.environ, "MOD_SELFTEST": "1"}, stdout=out,
                           stderr=subprocess.STDOUT, timeout=1200)
        except subprocess.TimeoutExpired:
            print("timed out")
    text = log.read_text(encoding="utf-8", errors="replace")
    for line in text.splitlines():
        if "SELFTEST FAIL" in line or "SELFTEST DONE" in line:
            print(line.strip()[-200:])
    passes = text.count("SELFTEST PASS")
    ok = "SELFTEST DONE failures=0" in text
    print(f"{sys.argv[1]}: {'OK' if ok else 'FAILED'} ({passes} passed checks, log {log})")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
