import pandas as pd
import matplotlib.pyplot as plt

instance_name = "inst-20J-50N"
path = f"results1/{instance_name}" # 

df = pd.read_csv(f"{path}/history.csv")

plt.figure(figsize=(10, 5))
plt.step(df["time"], df["objective"], where="post")
plt.xlabel("Time (s)")
plt.ylabel("Total flowtime (s)")
plt.title("Objective evolution")
plt.grid(alpha=0.3)
plt.tight_layout()
plt.savefig(f"{path}/convergence.png", dpi=300)
plt.show()