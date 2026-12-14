from argparse import ArgumentParser
from pathlib import Path

import pandas as pd
import matplotlib.pyplot as plt

parser = ArgumentParser()
parser.add_argument("folder", type=Path, nargs="?", help="Results folder printed by Main2")
path = parser.parse_args().folder
if path is None:
    root = Path(__file__).resolve().parent / "results2" / "inst-5J-5N"
    histories = list(root.glob("alpha-*/byFrames*/history.csv"))
    if not histories:
        parser.error("Run Main2 first or specify a results folder.")
    path = max(histories, key=lambda file: file.stat().st_mtime).parent

df = pd.read_csv(path / "history.csv")
if df.empty:
    parser.error(f"No solution recorded in {path}")

plt.figure(figsize=(10, 5))
plt.step(df["time"], df["objective"], where="post", marker=".", markersize=4)
plt.xlabel("Time (s)")
plt.ylabel("Total flowtime (s)")
plt.title(f"Objective evolution | {path.parent.parent.name} | {path.parent.name} | {path.name}")
plt.grid(alpha=0.3)
plt.tight_layout()
plt.savefig(path / "convergence.png", dpi=300)
if plt.get_backend().lower() != "agg":
    plt.show()
