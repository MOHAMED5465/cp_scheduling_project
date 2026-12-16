# Image Processing Scheduling using Constraint Programming

## Project Overview

This project addresses an image processing scheduling problem using Constraint Programming (CP). The objective is to optimize the assignment and scheduling of image processing tasks across heterogeneous machines while minimizing the total flowtime of the scenes.

The project is developed in Java using Choco Solver as part of the Constraint Programming course at IMT Atlantique. Three search strategies have been implemented and evaluated on instances of increasing size.

## Problem Description

A set of scenes arrives at a central server over time. Each scene consists of several frames that must be processed by machines with different network bandwidths and computational capabilities.

Before processing a frame, its corresponding scene must be transferred to the selected machine. A scene can be transferred to multiple machines, allowing its frames to be processed in parallel.

The main scheduling decisions are:

- Selecting the machines to which each scene is transferred.
- Assigning each frame to exactly one machine.
- Determining the starting times of scene transfers.
- Determining the starting times of frame processing operations.

Each machine can receive at most one scene and process at most one frame at a time. However, transfer and processing operations can be performed simultaneously on the same machine. Operations are non-preemptive.

The objective is to minimize the sum of scene flowtimes, where the flowtime of a scene is defined as the time between its arrival and the completion of its last frame.

## Constraint Programming Model

The model uses the following decision variables:

| Variable | Description |
|---|---|
| `X[s][f][m]` | Assignment of frame `f` of scene `s` to machine `m` |
| `Y[s][m]` | Transfer of scene `s` to machine `m` |
| `ST[s][m]` | Starting time of a scene transfer |
| `S[s][f][m]` | Starting time of a frame processing operation |
| `FT[s]` | Flowtime of scene `s` |

The model includes constraints ensuring:

- Unique machine assignment for each frame.
- Consistency between frame assignments and scene transfers.
- Respect of scene arrival times.
- Precedence between transfer and processing operations.
- Non-overlapping transfers on each machine.
- Non-overlapping processing operations on each machine.
- Correct computation of scene flowtimes.
- Zero starting times for inactive operations.

Resource capacity constraints are implemented using two independent `cumulative` global constraints of capacity 1 per machine. Binary assignment and transfer variables are used as task heights, so inactive tasks consume no resource capacity.

### Time Discretization

Real-valued dates and durations are converted to integers using a configurable discretization factor `alpha`:

```text
t_discrete = ceil(alpha * t_real)
```

The initial experiments used `alpha = 10`. The final experiments use `alpha = 1`, corresponding to a time resolution of one second.

Rounding up avoids underestimating durations or allowing operations to start before actual arrival times. This choice reduces the size of temporal variable domains while maintaining sufficient precision for the problem.

## Search Strategies

Three approaches combine greedy initialization through Choco hints with different search mechanisms. The hints guide the search without permanently fixing decision variables.

### Strategy 1 — Best-Solution-Guided Search

#### Greedy Warm Start

A greedy heuristic constructs a partial warm start by assigning frames to machines.

For each frame, the selected machine minimizes the following score:

```text
score(s, m) = load[m]
            + treatment_frame[s][m]
            + (1 - greedyY[s][m]) * transfer_duration[s][m]
```

The score accounts for:

- The current processing load of the machine.
- The processing duration of the frame.
- The additional transfer duration if the scene has not already been assigned to the machine.

The processing load is updated after each assignment.

Hints are provided for `X` and `Y`, while transfer and processing starting times are determined by the solver.

#### Search Configuration

The search explores variable families in the following order:

`Y → X → ST → S → FT`

| Variables | Variable selection | First value tried after the initial solution |
|---|---|---|
| `Y` | WDEG | Value in the best known solution, otherwise lower bound |
| `X` | WDEG | Value in the best known solution, otherwise upper bound |
| `ST`, `S`, `FT` | DOM/WDEG | Lower bound |

For binary variables, DOM/WDEG corresponds to WDEG while their domains contain both values.

The reference solution is updated whenever a better solution is found. If its value is no longer in the current domain, the default value selector is used.

This approach exploits information from previous solutions without excluding alternative assignments from the search space.

#### Restarts and Nogood Recording

The strategy uses:

- Luby restarts with a base budget of 100 failures.
- A maximum of 10,000 restarts.
- Nogood recording from restarts.

These mechanisms help reduce search stagnation and limit the repeated exploration of previously refuted subtrees.

### Strategy 2 — Scene-Based Search

Instead of exploring each variable family globally, this approach explores variables scene by scene, following the order:

`Y → X → ST → S`

Three scene orderings have been evaluated:

- `byArrival`: arrival time.
- `byFrames`: number of frames.
- `byWorkload`: estimated processing workload, calculated as the number of frames multiplied by the nominal frame duration.

Two greedy warm starts have been tested:

- **Scene-based greedy:** assigns an entire scene to the machine offering its earliest completion time. Hints are provided for `Y`.
- **Frame-based greedy:** assigns each frame to the machine offering its earliest completion time, accounting for each scene transfer only once per machine. Hints are provided for `X` and `Y`.

The frame-based greedy initialization was retained for the final experiments.

The experimental results show that the best scene ordering depends on the instance.

### Strategy 3 — Large Neighborhood Search (LNS)

This approach combines a complete greedy warm start with Large Neighborhood Search.

The initial schedule is provided through hints on `X`, `Y`, `ST` and `S`.

#### Initialization Heuristics

Two initialization heuristics have been tested:

- `FCFS_ECT`: processes scenes in arrival order and assigns each frame to the machine offering its earliest completion time.
- `FCFS_WHOLE`: processes scenes in arrival order and assigns all frames of each scene to the machine offering its earliest scene completion time.

#### Neighborhood Search

LNS fixes part of the frame assignment variables `X` to their values in the reference solution and searches for an improvement by releasing the remaining variables.

Transfer and processing starting times are not fixed by the neighborhood and are recomputed by the solver.

Two neighborhood configurations have been evaluated:

- `REVERSED_PROPAGATION_GUIDED`
- `BLACK_BOX`: combines random, propagation-guided and reversed propagation-guided neighborhoods.

A neighborhood is renewed after 100 failures or when an improving solution is found.

The final configuration uses:

`FCFS_ECT + BLACK_BOX`

Luby restarts and restart-based nogood recording are not used in this strategy.

### Additional Experiments

Several additional approaches have been investigated:

- Alternative variable orderings.
- Random variable selection.
- Random value selection.
- Geometric restarts.
- Different restart budgets.
- Symmetry-breaking constraints.

Symmetry breaking exploits the interchangeability of frames belonging to the same scene.

Although the tested symmetry-breaking formulations preserve the optimal objective value under the model assumptions, they degraded solution quality within the tested time limits and were therefore not retained.

## Experimental Evaluation

Experiments were conducted on three instances using the final one-second time discretization.

All objective values represent total flowtime in seconds. Lower values are better.

### Strategy 1 — Best-Solution-Guided Search

The following configurations were evaluated with a 120-second time limit on the first two instances:

| Configuration | 5J-5N | 10J-20N |
|---|---:|---:|
| Without warm start | ~6,000 | 16,073 |
| With warm start | 6,046 | 9,283 |
| Warm start + best-solution guidance | **4,548** | **7,369** |

Best-solution guidance reduced the objective by 24.8% and 20.6% relative to the warm-start-only configuration on the two instances, respectively.

The recorded convergence histories of the final strategy provide the following results:

| Instance | First objective | Best objective | Reduction | Solutions | Time to best (s) |
|---|---:|---:|---:|---:|---:|
| 5J-5N | 6,614 | 4,548 | 31.2% | 8 | 46.81 |
| 10J-20N | 9,294 | 7,369 | 20.7% | 27 | 108.72 |
| 20J-50N | 17,298 | 9,758 | 43.6% | 73 | 554.99 |

Reductions in this table are measured relative to the first solution of each run.

The results show that best-solution guidance allows the solver to progressively improve the initial solution on all three instances.

### Strategy 2 — Scene-Based Search

Results obtained with frame-based greedy initialization:

| Instance | Time limit | byArrival | byFrames | byWorkload |
|---|---:|---:|---:|---:|
| 5J-5N | 120 s | 4,273 | **3,284** | 3,324 |
| 10J-20N | 300 s | 7,566 | 5,582 | **5,399** |
| 20J-50N | 600 s | **7,066** | 10,437 | 11,460 |

The first solution was obtained in less than one second in all nine runs.

Although this strategy provides high-quality initial solutions, most runs did not improve the initial solution within the time limit.

### Strategy 3 — Large Neighborhood Search

Four configurations were evaluated on the 5J-5N instance with a 120-second time limit:

| Initialization | Neighborhood | Initial objective | Best objective |
|---|---|---:|---:|
| FCFS_ECT | REVERSED_PROPAGATION_GUIDED | 4,273 | 4,273 |
| FCFS_ECT | BLACK_BOX | 4,273 | **4,159** |
| FCFS_WHOLE | REVERSED_PROPAGATION_GUIDED | 6,252 | 6,136 |
| FCFS_WHOLE | BLACK_BOX | 6,252 | 6,121 |

LNS improved the initial solution in three of the four configurations, although the improvements were below 3%.

The retained configuration, `FCFS_ECT + BLACK_BOX`, obtained the following results:

| Instance | Time limit | Best objective |
|---|---:|---:|
| 5J-5N | 120 s | 4,159 |
| 10J-20N | 300 s | 6,745 |
| 20J-50N | 600 s | 7,066 |

### Best Recorded Results

| Instance | Strategy 1 | Strategy 2 | Strategy 3 | Best recorded objective |
|---|---:|---:|---:|---:|
| 5J-5N | 4,548 | **3,284** | 4,159 | **3,284** |
| 10J-20N | 7,369 | **5,399** | 6,745 | **5,399** |
| 20J-50N | 9,758 | **7,066** | **7,066** | **7,066** |

The three approaches exhibit different search behaviors:

- **Strategy 1** progressively improves its initial solution through best-solution guidance.
- **Strategy 2** obtains strong initial solutions through greedy initialization and scene ordering, but often stagnates afterward.
- **Strategy 3** improves the initial solution in several tested configurations, but its performance remains strongly dependent on the starting schedule.

These results represent the best recorded feasible solutions. Optimality has not been proven.

The comparison remains descriptive because the computational budgets are not identical across all experiments. Strategy 2 also reports the best result across three different scene orderings.

The total resolution time of the final Strategy 1 run on 20J-50N is not documented in its convergence history.

## Solution Export and Visualization

The framework collects several performance indicators:

- Best objective value.
- Time to best solution.
- Number of solutions found.
- Number of explored nodes.
- Number of failures and backtracks.
- Number of restarts.
- Number of propagations.

The evolution of the objective value over time is recorded in CSV files to generate convergence plots using Python and Matplotlib.

Scheduling solutions are also exported to CSV files with the following structure:

```text
machine,scene,frame,type,start,end,duration
```

These files allow further analysis and visualization of transfer and processing operations through Gantt charts.

## Project Structure

```text
cp_scheduling_project/
│
├── src/
│   ├── Main1.java
│   ├── Main2.java
│   ├── Main3.java
│   ├── SchedulingModel1.java
│   ├── SchedulingModel2.java
│   ├── SchedulingModel3.java
│   ├── Machine.java
│   ├── Scene.java
│   ├── Instance.java
│   └── DataLoader.java
│
├── data/
│   ├── inst-5J-5N/
│   ├── inst-10J-20N/
│   └── inst-20J-50N/
│
├── lib/
├── results1/
├── results2/
├── results3/
├── plot_convergence_1.py
├── plot_convergence_2.py
├── plot_convergence_3.py
└── README.md
```

The structure highlights the main model files, shared components, benchmark instances and Strategy 1 output files.

## Technologies

- Java
- Choco Solver 6.0.1
- Gson
- Python
- Pandas
- Matplotlib

## Academic Context

This project was developed as part of the Constraint Programming course within the MAORI specialization at IMT Atlantique.