from argparse import ArgumentParser
from pathlib import Path

import pandas as pd
import matplotlib.pyplot as plt

parser = ArgumentParser()
parser.add_argument("folder", type=Path, nargs="?", help="Results folder printed by Main2")
parser.add_argument("--until", type=float, help="Extend the best known value to the observed stopping time in seconds")
args = parser.parse_args()
path = args.folder
if path is None:
    root = Path(__file__).resolve().parent / "results2" / "inst-10J-20N"
    histories = list(root.glob("alpha-1/by*/history.csv"))
    if not histories:
        parser.error("Run Main2 first or specify a results folder.")
    path = max(histories, key=lambda file: file.stat().st_mtime).parent

df = pd.read_csv(path / "history.csv")
if df.empty:
    parser.error(f"No solution recorded in {path}")

plt.figure(figsize=(10, 5))
line, = plt.step(df["time"], df["objective"], where="post", marker=".", markersize=4)
if args.until is not None:
    last_time = df["time"].iloc[-1]
    best = df["objective"].iloc[-1]
    if args.until < last_time:
        parser.error("--until must not precede the last recorded solution.")
    # Continue the plateau without marking a new solution or editing history.csv.
    plt.hlines(best, last_time, args.until, color=line.get_color())
    plt.xlim(0, args.until)
    plt.annotate(f"{best:g} s", (args.until, best), xytext=(-8, 8),
                 textcoords="offset points", ha="right")
plt.xlabel("Time (s)")
plt.ylabel("Total flowtime (s)")
plt.title(f"Objective evolution | {path.parent.parent.name} | {path.parent.name} | {path.name}")
plt.grid(alpha=0.3)
plt.tight_layout()
plt.savefig(path / "convergence.png", dpi=300)
if plt.get_backend().lower() != "agg":
    plt.show()
