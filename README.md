# Image Processing Scheduling using Constraint Programming

## Project Overview

This project addresses an image processing scheduling problem using Constraint Programming (CP). The objective is to optimize the distribution and scheduling of image processing tasks across a set of heterogeneous machines while minimizing the total flowtime of the scenes.

The project is developed in Java using the Choco Solver library as part of the Constraint Programming course at IMT Atlantique.

**Project status: Work in progress.**

## Problem Description

A set of scenes arrives at a central server over time. Each scene consists of several frames that must be processed by a set of machines with different network bandwidths and computational capabilities.

Before processing a frame, its corresponding scene must be transferred to the selected machine. A scene can be transferred to multiple machines, allowing its frames to be processed in parallel.

The main scheduling decisions are:

- Selecting the machines to which each scene is transferred.
- Assigning each frame to a machine.
- Determining the starting times of scene transfers.
- Determining the starting times of frame processing.

Each machine can receive at most one scene and process at most one frame at a time. However, transfer and processing operations can be performed simultaneously on the same machine.

The objective is to minimize the sum of the flowtimes of all scenes, where the flowtime of a scene is defined as the time between its arrival and the completion of its last frame.

## Constraint Programming Model

The problem is formulated as a Constraint Programming model with the following decision variables:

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

Resource capacity constraints are implemented using the `cumulative` global constraint.

Since transfer and processing durations are initially represented by real numbers, a time discretization factor of 10 is used to achieve a precision of one tenth of a second.

## Search Strategies

Finding feasible solutions is relatively fast for some search configurations. However, improving these solutions and proving optimality remain challenging due to the size and complexity of the search space.

Several search strategies have been implemented and evaluated to improve solver performance.

### Variable Selection

Different variable ordering strategies have been tested. The currently preferred strategy explores the decision variable families in the following order:

`Y → X → ST → S → FT`

The variable selection heuristics are:

- **WDEG** for binary assignment and transfer variables.
- **DOM/WDEG** for temporal and flowtime variables.

These adaptive heuristics use information collected from previous failures to guide the search.

### Value Selection

The current value selection strategy is:

| Variable | Preferred value |
|---|---|
| `Y` | 0 |
| `X` | 1 |
| `ST` | Lower bound |
| `S` | Lower bound |
| `FT` | Lower bound |

The objective is to limit unnecessary transfers, propagate frame assignments efficiently, and schedule operations as early as possible.

Alternative variable orderings and value selection strategies have also been evaluated.

### Restart Strategies

Restart mechanisms have been introduced to reduce search stagnation and encourage the exploration of different regions of the search space.

Two restart policies have been tested:

- Geometric Restart
- Luby Restart

Nogood recording is also used to avoid repeating certain unsuccessful combinations of decisions.

Preliminary experiments showed that Luby Restart performed better than Geometric Restart on the tested instance.

### Symmetry Breaking

Frames belonging to the same scene are interchangeable because their processing durations depend on the scene and the selected machine, rather than their individual indices.

Two symmetry-breaking formulations have been investigated:

- Ordering frames assigned to the same machine according to their indices.
- Ordering all frames of a scene according to their effective processing starting times.

Although both formulations preserve the optimal objective value under the assumptions of the model, preliminary experiments showed a degradation in solver performance.

Further investigation is required to identify more efficient symmetry-breaking constraints.

## Experimental Evaluation

The implemented framework allows different search strategies to be compared under identical time limits.

The following performance indicators are collected:

- Best objective value.
- Time to best solution.
- Number of solutions found.
- Number of explored nodes.
- Number of failures and backtracks.
- Number of restarts.
- Number of propagations.

The evolution of the objective value over time is also recorded to generate convergence plots.

Scheduling solutions are exported to CSV files, allowing further analysis and visualization through Gantt charts.

## Project Structure

```text
cp_scheduling_project/
│
├── src/
│   ├── Main.java
│   ├── Machine.java
│   ├── Scene.java
│   ├── Instance.java
│   ├── DataLoader.java
│   └── SchedulingModel.java
│
├── data/
│   ├── inst-5J-5N/
│   ├── inst-10J-20N/
│   └── inst-20J-50N/
│
├── lib/
├── results/
├── plot_convergence.py
└── README.md
```

## Technologies

- Java
- Choco Solver 6.0.1
- Gson
- Python
- Pandas
- Matplotlib
- LaTeX

## Future Work

The project is currently under development. The next steps include:

- Investigating additional variable and value selection heuristics.
- Designing problem-specific search strategies that exploit the structure of the scheduling problem.
- Developing machine selection heuristics based on computational capabilities, transfer costs and machine availability.
- Investigating alternative symmetry-breaking formulations.
- Tuning restart strategies and their parameters.
- Exploring Large Neighborhood Search (LNS).
- Evaluating solver performance on larger instances.
- Conducting a systematic comparison of the implemented search strategies.

The main goal is to improve the quality of the solutions obtained within a limited computational budget.

## Academic Context

This project is developed as part of the Constraint Programming course within the MAORI specialization at IMT Atlantique.