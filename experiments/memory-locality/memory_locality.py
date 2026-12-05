
import time
import numpy as np
import pandas as pd
import matplotlib.pyplot as plt

# Create an array containing 10 million integers
N = 10_000_000
data = np.arange(N, dtype=np.int32)

# Warm-up
np.sum(data)

# Sequential memory access
start = time.perf_counter()
sequential_sum = np.sum(data)
sequential_time = time.perf_counter() - start

# Generate random indices
rng = np.random.default_rng(42)
indices = rng.permutation(N)

# Random indirect memory access (NumPy advanced indexing)
start = time.perf_counter()
random_sum = np.sum(data[indices])
random_time = time.perf_counter() - start

# Verify results
print("TASKSTORM MEMORY LOCALITY EXPERIMENT")
print("-----------------------------------")
print(f"Array elements: {N:,}")
print(f"Sequential time: {sequential_time:.5f} seconds")
print(f"Random time: {random_time:.5f} seconds")
print(f"Sequential sum: {sequential_sum}")
print(f"Random sum: {random_sum}")
print(f"Results match: {sequential_sum == random_sum}")

if sequential_time > 0:
    print(f"Random / Sequential ratio: {random_time / sequential_time:.2f}x")

# Save fresh experimental results
results = pd.DataFrame([
    {
        "Access Pattern": "Sequential",
        "Execution Time (seconds)": sequential_time
    },
    {
        "Access Pattern": "Random",
        "Execution Time (seconds)": random_time
    }
])

results.to_csv("memory_locality_results.csv", index=False)

# Generate comparison graph
plt.figure(figsize=(8, 5))
plt.bar(
    results["Access Pattern"],
    results["Execution Time (seconds)"]
)

plt.title("TaskStorm: Memory Locality Performance")
plt.xlabel("Memory Access Pattern")
plt.ylabel("Execution Time (seconds)")
plt.grid(axis="y", alpha=0.3)
plt.tight_layout()

plt.savefig("memory_locality_comparison.png", dpi=300)
plt.show()

print("\nMemory locality experiment completed.")
