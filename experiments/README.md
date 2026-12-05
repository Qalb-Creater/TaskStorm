# TaskStorm — Parallel Computing Experiments

## Overview

This directory contains the experimental work conducted for TaskStorm, an intelligent distributed task scheduling platform. These experiments demonstrate GPU computing, cache replacement strategies, and memory locality.

## 1. CUDA GPU Computing

**Hardware:** NVIDIA Tesla T4 GPU (Google Colab)  
**CUDA Version:** 13.0

Three parallel computing operations were implemented and compared against CPU execution:

| Experiment | CPU Time (ms) | GPU Kernel Time (ms) | Speedup |
|---|---:|---:|---:|
| Vector Addition | 4.03938 | 0.262528 | 15.39x |
| Matrix Multiplication | 56.7412 | 0.827712 | 68.55x |
| Image Inversion | 0.185775 | 0.052512 | 3.54x |

All three experiments produced correct results.

**Important:** GPU timings represent kernel execution time only. Memory allocation and host-to-device/device-to-host transfers are excluded. Therefore, these speedups do not represent total application speedup.

Files:
- `cuda/taskstorm_cuda.cu` — CUDA source code.
- `cuda/cuda_results.json` — Experimental results.

## 2. FIFO and LRU Cache Replacement

FIFO (First-In, First-Out) and LRU (Least Recently Used) page replacement algorithms were simulated using Python.

The experiment compared cache hits, page faults, and hit ratios at different cache capacities.

| Cache Capacity | FIFO Hits | FIFO Faults | LRU Hits | LRU Faults |
|---:|---:|---:|---:|---:|
| 2 | 1 | 14 | 1 | 14 |
| 3 | 4 | 11 | 4 | 11 |
| 4 | 3 | 12 | 5 | 10 |
| 5 | 10 | 5 | 10 | 5 |

**Observation:** In this particular page-reference sequence, FIFO page faults increased from 11 to 12 when capacity increased from 3 to 4. This demonstrates Belady's anomaly. LRU did not show this behavior in the tested sequence.

Files:
- `cache/cache_results.csv` — Experimental data.
- `cache/cache_comparison.png` — Comparison graph.

**Note:** These are software simulations of replacement policies, not measurements of physical GPU cache hardware.

## 3. Memory Locality Experiment

This experiment compared sequential and random data access using NumPy.

**Array size:** 10,000,000 elements.

| Access Pattern | Execution Time |
|---|---:|
| Sequential | 0.00501 seconds |
| Random | 0.10423 seconds |

**Random / Sequential Ratio:** 20.8x

Both operations produced the same sum:

`49999995000000`

**Observation:** Sequential access was substantially faster in this experiment than indirect random gathering.

**Limitation:** The random operation uses NumPy advanced indexing, which creates a reordered copy. Its execution time therefore includes indexing and copying overhead, not only hardware cache-miss costs.

Files:
- `memory-locality/memory

## 4. Additional Reproducibility and Dell Testing

The Python experiments were also executed locally on a Windows laptop to verify that the experiment scripts work outside Google Colab.

### FIFO and LRU

Source code: `cache/cache_experiment.py`

The script:
- Simulates FIFO and LRU page replacement.
- Tests cache capacities of 2, 3, 4, and 5.
- Calculates hits, page faults, and hit ratios.
- Generates a CSV results file and comparison graph.

### Memory Locality

Source code: `memory-locality/memory_locality.py`

**Local Dell execution results:**

| Access Pattern | Execution Time |
|---|---:|
| Sequential | 0.00934 seconds |
| Random | 0.16611 seconds |

- Random / Sequential ratio: 17.79x
- Both operations produced the same sum: `49999995000000`.

The original Google Colab results are preserved separately:
- `memory_locality_colab_results.csv`
- `memory_locality_colab_comparison.png`

### Running the Python Experiments

Install dependencies:

`python -m pip install numpy pandas matplotlib`

Run the cache experiment from its directory:

`python cache_experiment.py`

Run the memory locality experiment from its directory:

`python memory_locality.py`

**Measurement limitation:** Random memory access uses NumPy advanced indexing, which includes data-copying overhead. Results should not be interpreted as pure hardware cache-miss measurements.

### Reproducibility

The Python source files, CUDA source code, CSV results, graphs, and documentation are included so that the experiments can be inspected and reproduced.