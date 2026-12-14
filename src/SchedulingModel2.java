import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.Task;
import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.search.strategy.strategy.AbstractStrategy;
import org.chocosolver.solver.search.strategy.selectors.variables.DomOverWDeg;
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainMax;
import org.chocosolver.solver.search.limits.FailCounter;

public class SchedulingModel2 {

    private  Instance instance;
    private  Model model;
    private BoolVar[][][] X;
    private BoolVar[][] Y;
    private IntVar[][] ST;
    private IntVar[][][] S;
    private IntVar[] FT;
    private IntVar objective;
    private Solution solution;  
    private final List<double[]> history = new ArrayList<>();

    public SchedulingModel2(Instance instance) {

        this.instance = instance;
        this.model = new Model("Scene Scheduling");
    }

    private void createVariables() {
        int nbMachines = instance.getNbMachines();
        int nbScenes = instance.getNbScenes();
        int H = instance.H;

        // X: Frame assignment
        X = new BoolVar[nbScenes][][];

        for (int s = 0; s < nbScenes; s++) {
            X[s] = model.boolVarMatrix(
                "x_" + s,
                instance.nbFrames[s],
                nbMachines
            );
        }

        // Y: Scene transfer
        Y = model.boolVarMatrix("y", nbScenes, nbMachines);

        // ST: Transfer starting times
        ST = new IntVar[nbScenes][nbMachines];

        for (int s = 0; s < nbScenes; s++) {
            for (int m = 0; m < nbMachines; m++) {
                ST[s][m] = model.intVar(
                    "st_" + s + "_" + m,
                    0,
                    H - instance.transferDuration[s][m]
                );
            }
        }

        // S: Treatment starting times
        S = new IntVar[nbScenes][][];

        for (int s = 0; s < nbScenes; s++) {

            S[s] = new IntVar[instance.nbFrames[s]][nbMachines];

            for (int f = 0; f < instance.nbFrames[s]; f++) {
                for (int m = 0; m < nbMachines; m++) {
                    S[s][f][m] = model.intVar(
                        "s_" + s + "_" + f + "_" + m,
                        0,
                        H - instance.treatmentFrame[s][m]
                    );
                }
            }
        }

        // FT: Scene flowtimes
        FT = new IntVar[nbScenes];

        for (int s = 0; s < nbScenes; s++) {
            FT[s] = model.intVar(
                "ft_" + s,
                0,
                H - instance.arrivingTime[s]
            );
        }

    }

    private void createConstraints() {
        int nbScenes = instance.getNbScenes();
        int nbMachines = instance.getNbMachines();
        int H = instance.H;

        for (int s = 0; s < nbScenes; s++) {
            for (int f = 0; f < instance.nbFrames[s]; f++) {
                model.sum(X[s][f], "=", 1).post();
            }
        }

        // C2: Link between transfer and treatment
        for (int s = 0; s < nbScenes; s++) {
            for (int m = 0; m < nbMachines; m++) {

                BoolVar[] frames = new BoolVar[instance.nbFrames[s]];

                for (int f = 0; f < instance.nbFrames[s]; f++) {
                    frames[f] = X[s][f][m];
                }

                model.max(Y[s][m], frames).post();
            }
        }

        // C3: Respect scene arrival times
        for (int s = 0; s < nbScenes; s++) {
            for (int m = 0; m < nbMachines; m++) {

                model.ifThen(
                    model.arithm(Y[s][m], "=", 1),
                    model.arithm(ST[s][m], ">=", instance.arrivingTime[s])
                );
            }
        }

        // C4: Precedence between transfer and treatment
        for (int s = 0; s < nbScenes; s++) {
            for (int f = 0; f < instance.nbFrames[s]; f++) {
                for (int m = 0; m < nbMachines; m++) {

                    model.ifThen(
                        model.arithm(X[s][f][m], "=", 1),
                        model.arithm(
                            S[s][f][m], "-", ST[s][m],
                            ">=", instance.transferDuration[s][m]
                        )
                    );
                }
            }
        }

        // C5: Non-overlapping transfers
        for (int m = 0; m < nbMachines; m++) {

            Task[] tasks = new Task[nbScenes];
            IntVar[] heights = new IntVar[nbScenes];

            for (int s = 0; s < nbScenes; s++) {

                tasks[s] = new Task(
                    ST[s][m],
                    instance.transferDuration[s][m]
                );

                heights[s] = Y[s][m];
            }

            model.cumulative(
                tasks,
                heights,
                model.intVar(1)
            ).post();
        }

        // C6: Non-overlapping treatments
        int totalFrames = 0;

        for (int s = 0; s < nbScenes; s++) {
            totalFrames += instance.nbFrames[s];
        }

        for (int m = 0; m < nbMachines; m++) {

            Task[] tasks = new Task[totalFrames];
            IntVar[] heights = new IntVar[totalFrames];

            int k = 0;

            for (int s = 0; s < nbScenes; s++) {
                for (int f = 0; f < instance.nbFrames[s]; f++) {

                    tasks[k] = new Task(
                        S[s][f][m],
                        instance.treatmentFrame[s][m]
                    );

                    heights[k] = X[s][f][m];

                    k++;
                }
            }

            model.cumulative(
                tasks,
                heights,
                model.intVar(1)
            ).post();
        }

        // C7: Compute scene flowtimes
        for (int s = 0; s < nbScenes; s++) {

            IntVar[] ends = new IntVar[
                instance.nbFrames[s] * nbMachines
            ];

            int k = 0;

            for (int f = 0; f < instance.nbFrames[s]; f++) {
                for (int m = 0; m < nbMachines; m++) {

                    IntVar end = model.intVar(
                        "e_" + s + "_" + f + "_" + m,
                        0, H
                    );

                    model.ifThen(
                        model.arithm(X[s][f][m], "=", 1),
                        model.arithm(
                            end, "-", S[s][f][m],
                            "=", instance.treatmentFrame[s][m]
                        )
                    );

                    model.ifThen(
                        model.arithm(X[s][f][m], "=", 0),
                        model.arithm(end, "=", 0)
                    );

                    ends[k] = end;
                    k++;
                }
            }

            // Completion time of scene s
            IntVar completionTime = model.intVar(
                "completion_" + s,
                instance.arrivingTime[s],
                H
            );

            model.max(completionTime, ends).post();

            // Flowtime = completion time - arrival time
            model.arithm(
                completionTime, "-", FT[s],
                "=", instance.arrivingTime[s]
            ).post();
        }

        // C8: Fix unused starting times
        for (int s = 0; s < nbScenes; s++) {
            for (int m = 0; m < nbMachines; m++) {

                model.ifThen(
                    model.arithm(Y[s][m], "=", 0),
                    model.arithm(ST[s][m], "=", 0)
                );

                for (int f = 0; f < instance.nbFrames[s]; f++) {

                    model.ifThen(
                        model.arithm(X[s][f][m], "=", 0),
                        model.arithm(S[s][f][m], "=", 0)
                    );
                }
            }
        }

    }

    private void createObjective() {
        int upperBound = 0;

        for (int s = 0; s < instance.nbScenes; s++) {
            upperBound += instance.H - instance.arrivingTime[s];
        }

        objective = model.intVar("objective", 0, upperBound);

        model.sum(FT, "=", objective).post();

        model.setObjective(Model.MINIMIZE, objective);
    }

    public void buildModel(String orderName) {
        buildModel(orderName, "none");
    }

    public void buildModel(String orderName, boolean useHints) {
        if (useHints) {
            buildModel(orderName, "greedy");
        } else {
            buildModel(orderName, "none");
        }
    }

    public void buildModel(String orderName, String hintMode) {
        createVariables();
        createConstraints();
        createObjective();
        configureSearch(orderName, hintMode);
    }

    public void solve(String timeLimit) {

        Solver solver = model.getSolver();
        solver.limitTime(timeLimit);

        solution = new Solution(model);
        history.clear();

        while (solver.solve()) {

            solution.record();

            double time = solver.getTimeCount();
            double obj = instance.toSeconds(objective.getValue());

            history.add(new double[]{time, obj});

            System.out.println("Time: " + time + " | Objective: " + obj);
        }

        solver.printStatistics();
    }

    public void displaySolution() {
        if (solution != null && solution.exists()) {
            System.out.println("Total flowtime: "
                + instance.toSeconds(solution.getIntVal(objective)));
        } else {
            System.out.println("No solution found.");
        }
    }

    public void saveSolution(Path folder) throws IOException {

        if (solution == null || !solution.exists()) {
            System.out.println("No solution to save.");
            return;
        }

        try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(folder.resolve("schedule.csv")))) {

            writer.println("machine,scene,frame,type,start,end,duration");

            for (int s = 0; s < instance.nbScenes; s++) {
                for (int m = 0; m < instance.nbMachines; m++) {

                    // Transfers
                    if (solution.getIntVal(Y[s][m]) == 1) {

                        int start = solution.getIntVal(ST[s][m]);
                        int duration = instance.transferDuration[s][m];

                        writer.printf(Locale.US,
                            "%d,%d,,transfer,%.1f,%.1f,%.1f%n",
                            m, s,
                            instance.toSeconds(start),
                            instance.toSeconds(start + duration),
                            instance.toSeconds(duration)
                        );
                    }

                    // Treatments
                    for (int f = 0; f < instance.nbFrames[s]; f++) {

                        if (solution.getIntVal(X[s][f][m]) == 1) {

                            int start = solution.getIntVal(S[s][f][m]);
                            int duration = instance.treatmentFrame[s][m];

                            writer.printf(Locale.US,
                                "%d,%d,%d,treatment,%.1f,%.1f,%.1f%n",
                                m, s, f,
                                instance.toSeconds(start),
                                instance.toSeconds(start + duration),
                                instance.toSeconds(duration)
                            );
                        }
                    }
                }
            }
        }

        System.out.println("Solution saved successfully.");
    }

    public void saveHistory(Path folder) throws IOException {
        try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(folder.resolve("history.csv")))) {

            writer.println("time,objective");

            for (double[] point : history) {
                writer.println(point[0] + "," + point[1]);
            }
        }
    }

    private Integer[] sceneIndices() {
        Integer[] order = new Integer[instance.nbScenes];
        for (int scene = 0; scene < instance.nbScenes; scene++) {
            order[scene] = scene;
        }
        return order;
    }

    private Integer[] orderByArrival() {
        Integer[] order = sceneIndices();
        // Use the original arrival times before rounding. Ties keep the input order.
        Arrays.sort(order, Comparator.comparingDouble(index -> instance.scenes.get(index).arrivingTime));
        return order;
    }

    private Integer[] orderByFrames() {
        Integer[] order = sceneIndices();
        Arrays.sort(order, Comparator.comparingInt(scene -> instance.nbFrames[scene]));
        return order;
    }

    private Integer[] orderByWorkload() {
        Integer[] order = sceneIndices();
        // Base computation time before machine assignment, excluding transfers.
        Arrays.sort(order, Comparator.comparingDouble(index -> {
            Scene scene = instance.scenes.get(index);
            return scene.nbFrames * scene.frameDuration;
        }));
        return order;
    }

    private void addGreedyHints(Integer[] order) {
        Solver solver = model.getSolver();
        // Transfers and computations have separate capacity constraints.
        long[] transferFree = new long[instance.nbMachines];
        long[] computeFree = new long[instance.nbMachines];

        for (int scene : order) {
            int bestMachine = -1;
            long bestFinish = Long.MAX_VALUE;
            long bestTransferEnd = 0;

            // Estimate completion if one machine processes all frames of this scene.
            for (int m = 0; m < instance.nbMachines; m++) {
                long transferStart = Math.max(instance.arrivingTime[scene], transferFree[m]);
                long transferEnd = transferStart + instance.transferDuration[scene][m];
                long computeStart = Math.max(transferEnd, computeFree[m]);
                long finish = computeStart + (long) instance.nbFrames[scene] * instance.treatmentFrame[scene][m];

                if (finish < bestFinish) {
                    bestMachine = m;
                    bestFinish = finish;
                    bestTransferEnd = transferEnd;
                }
            }

            // Suggest Y values only. The solver can still use several machines.
            for (int m = 0; m < instance.nbMachines; m++) {
                if (m == bestMachine) {
                    solver.addHint(Y[scene][m], 1);
                } else {
                    solver.addHint(Y[scene][m], 0);
                }
            }
            transferFree[bestMachine] = bestTransferEnd;
            computeFree[bestMachine] = bestFinish;
            System.out.println("Hint: scene " + scene + " -> machine " + bestMachine);
        }
    }

    private void addFrameGreedyHints(Integer[] order) {
        Solver solver = model.getSolver();
        long[] transferFree = new long[instance.nbMachines];
        long[] computeFree = new long[instance.nbMachines];

        for (int scene : order) {
            long[] dataReady = new long[instance.nbMachines];
            int[] frameCount = new int[instance.nbMachines];

            // Estimate one transfer per candidate machine. Nothing is reserved yet.
            for (int m = 0; m < instance.nbMachines; m++) {
                long transferStart = Math.max(instance.arrivingTime[scene], transferFree[m]);
                dataReady[m] = transferStart + instance.transferDuration[scene][m];
            }

            for (int frame = 0; frame < instance.nbFrames[scene]; frame++) {
                int bestMachine = -1;
                long bestFinish = Long.MAX_VALUE;

                // Compare the finish time of just this frame on each machine.
                for (int m = 0; m < instance.nbMachines; m++) {
                    long computeStart = Math.max(dataReady[m], computeFree[m]);
                    long finish = computeStart + instance.treatmentFrame[scene][m];
                    if (finish < bestFinish) {
                        bestFinish = finish;
                        bestMachine = m;
                    }
                }

                computeFree[bestMachine] = bestFinish;
                frameCount[bestMachine]++;

                // Suggest one machine for this frame.
                for (int m = 0; m < instance.nbMachines; m++) {
                    if (m == bestMachine) {
                        solver.addHint(X[scene][frame][m], 1);
                    } else {
                        solver.addHint(X[scene][frame][m], 0);
                    }
                }
            }

            // Only machines that received frames need the scene data.
            for (int m = 0; m < instance.nbMachines; m++) {
                if (frameCount[m] > 0) {
                    solver.addHint(Y[scene][m], 1);
                    transferFree[m] = dataReady[m];
                } else {
                    solver.addHint(Y[scene][m], 0);
                }
            }
            System.out.println("Hint: scene " + scene + " -> frames per machine " + Arrays.toString(frameCount));
        }
    }

    private void configureSearch(String orderName, String hintMode) {
        Integer[] order = switch (orderName) {
            case "byArrival" -> orderByArrival();
            case "byFrames" -> orderByFrames();
            case "byWorkload" -> orderByWorkload();
            default -> throw new IllegalArgumentException("Unknown scene order: " + orderName);
        };
        System.out.println("Scene order: " + Arrays.toString(order));
        List<AbstractStrategy<?>> strategies = new ArrayList<>();

        // Keep the same variable and value choices, but group decisions by scene.
        for (int scene : order) {
            // Only X and S still have two dimensions here (frame, machine).
            IntVar[] x = Arrays.stream(X[scene])
                .flatMap(Arrays::stream).toArray(IntVar[]::new);
            IntVar[] starts = Arrays.stream(S[scene])
                .flatMap(Arrays::stream).toArray(IntVar[]::new);

            strategies.add(Search.domOverWDegSearch(Y[scene]));
            strategies.add(Search.intVarSearch(new DomOverWDeg<>(x, 0), new IntDomainMax(), x));
            strategies.add(Search.domOverWDegSearch(ST[scene]));
            strategies.add(Search.domOverWDegSearch(starts));
        }

        // Flowtimes follow from the completion times of the assigned frames.
        strategies.add(Search.domOverWDegSearch(FT));

        Solver solver = model.getSolver();
        solver.setSearch(strategies.toArray(AbstractStrategy<?>[]::new));
        solver.setLubyRestart(
            100, new FailCounter(model, 100), 1000
        );
        solver.setNoGoodRecordingFromRestarts();
        switch (hintMode) {
            case "none" -> { }
            case "greedy" -> addGreedyHints(order);
            case "frameGreedy" -> addFrameGreedyHints(order);
            default -> throw new IllegalArgumentException("Unknown hint mode: " + hintMode);
        }
    }

}
