import glob
import os

import matplotlib.pyplot as plt
import pandas as pd

instance_name = "inst-20J-50N"

time_limit = 120

root = f"results3/{instance_name}"


runs = sorted(
    d for d in glob.glob(f"{root}/*")
    if os.path.isfile(os.path.join(d, "history.csv"))
)

if not runs:
    raise SystemExit(f"Aucun history.csv trouvé dans {root}/*/ : lance d'abord Main3.")

for path in runs:

    df = pd.read_csv(os.path.join(path, "history.csv"))

    if df.empty:
        print(f"[{os.path.basename(path)}] aucune solution trouvée, courbe ignorée.")
        continue

    t = df["time"].tolist()
    obj = df["objective"].tolist()

    
    t_end = max(time_limit, t[-1])

    plt.figure(figsize=(10, 5))
    plt.step(t + [t_end], obj + [obj[-1]], where="post")

    
    plt.plot(t, obj, "o", markersize=5)

    
    plt.axvline(t[-1], color="gray", linestyle="--", alpha=0.7,
                label=f"dernière solution : {t[-1]:.1f} s")

    plt.xlim(0, t_end)
    plt.xlabel("Time (s)")
    plt.ylabel("Total flowtime (s)")
    plt.title("Objective evolution")
    plt.grid(alpha=0.3)
    plt.legend()
    plt.tight_layout()
    plt.savefig(os.path.join(path, "convergence.png"), dpi=300)
    plt.close()

    print(f"[{os.path.basename(path)}] convergence.png créé")