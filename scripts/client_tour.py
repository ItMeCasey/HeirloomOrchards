"""Runs a dev camera tour in a hidden client: python scripts/client_tour.py [shapes|holders|trees]. Pictures land in neoforge-26.3/run/screenshots.

Without an argument it is the orchard tour; with "shapes" every block stands with its outline and collision drawn on it, and with "holders" the press, rack and tap
stand at every fill. "trees" grows all 32 kinds, plain and ancient.
"""
import subprocess
import sys
from pathlib import Path

HOME = Path.home()
MODULE = Path(__file__).resolve().parent.parent / "neoforge-26.3"
gradle = f'"C:\\Program Files\\Git\\usr\\bin\\bash.exe" {HOME.as_posix()}/.claude/tools/gradle-slot.sh ./gradlew runClient --no-daemon -PdevTools'
subprocess.run(["powershell", "-NoProfile", "-File", str(HOME / ".claude/tools/launch-isolated.ps1"), "-Run", "-Desktop", "OrchardTour",
                "-WorkDir", str(MODULE.parent), "-RunDir", str(MODULE / "run"),
                "-Command", f'cd /d "{MODULE}" && set "HEIRLOOMORCHARDS_TOUR={sys.argv[1] if len(sys.argv) > 1 else 1}"&& {gradle}'], check=True)
