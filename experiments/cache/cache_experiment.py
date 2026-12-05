
from collections import deque
import pandas as pd
import matplotlib.pyplot as plt


def fifo(pages, capacity):
    cache = deque()
    hits = 0
    faults = 0

    for page in pages:
        if page in cache:
            hits += 1
        else:
            faults += 1
            if len(cache) == capacity:
                cache.popleft()
            cache.append(page)

    return hits, faults


def lru(pages, capacity):
    cache = []
    hits = 0
    faults = 0

    for page in pages:
        if page in cache:
            hits += 1
            cache.remove(page)
            cache.append(page)
        else:
            faults += 1
            if len(cache) == capacity:
                cache.pop(0)
            cache.append(page)

    return hits, faults


pages = [1, 2, 3, 1, 4, 1, 2, 5, 1, 2, 3, 4, 5, 1, 2]

results = []

for capacity in [2, 3, 4, 5]:
    fifo_hits, fifo_faults = fifo(pages, capacity)
    lru_hits, lru_faults = lru(pages, capacity)

    results.append({
        "Cache Capacity": capacity,
        "FIFO Hits": fifo_hits,
        "FIFO Faults": fifo_faults,
        "FIFO Hit Ratio (%)": round(fifo_hits / len(pages) * 100, 2),
        "LRU Hits": lru_hits,
        "LRU Faults": lru_faults,
        "LRU Hit Ratio (%)": round(lru_hits / len(pages) * 100, 2)
    })

df = pd.DataFrame(results)
df.to_csv("cache_results.csv", index=False)

df.plot(
    x="Cache Capacity",
    y=["FIFO Faults", "LRU Faults"],
    kind="bar",
    figsize=(9, 5)
)

plt.title("TaskStorm: FIFO vs LRU Page Faults")
plt.ylabel("Number of Page Faults")
plt.xlabel("Cache Capacity")
plt.tight_layout()
plt.savefig("cache_comparison.png", dpi=300)
plt.show()

print(df.to_string(index=False))
print("\nCache experiment completed.")
