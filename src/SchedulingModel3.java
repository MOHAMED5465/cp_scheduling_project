import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.limits.FailCounter;
import org.chocosolver.solver.search.loop.lns.INeighborFactory;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainMax;
import org.chocosolver.solver.search.strategy.selectors.variables.DomOverWDeg;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.Task;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class SchedulingModel3 {

    public enum HintStrategy {
        FCFS_ECT,
        FCFS_WHOLE
    }

    public enum LnsStrategy {
        REVERSED_PROPAGATION_GUIDED,
        BLACK_BOX
    }

    private final HintStrategy hintStrategy;
    private final LnsStrategy lnsStrategy;
    private final int lnsFailLimit;

    private Instance instance;
    private Model model;
    private BoolVar[][][] X;
    private BoolVar[][] Y;
    private IntVar[][] ST;
    private IntVar[][][] S;
    private IntVar[] FT;
    private IntVar objective;
    private Solution solution;
    private final List<double[]> history = new ArrayList<>();

    public SchedulingModel3(Instance instance,
                            HintStrategy hintStrategy,
                            LnsStrategy lnsStrategy,
                            int lnsFailLimit) {

        this.instance = instance;
        this.hintStrategy = hintStrategy;
        this.lnsStrategy = lnsStrategy;
        this.lnsFailLimit = lnsFailLimit;
        this.model = new Model("Scene Scheduling");
    }

    private void createVariables() {
        int nbMachines = instance.getNbMachines();
        int nbScenes = instance.getNbScenes();
        int H = instance.H;

        X = new BoolVar[nbScenes][][];

        for (int s = 0; s < nbScenes; s++) {
            X[s] = model.boolVarMatrix(
                "x_" + s,
                instance.nbFrames[s],
                nbMachines
            );
        }

        Y = model.boolVarMatrix("y", nbScenes, nbMachines);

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

        for (int s = 0; s < nbScenes; s++) {
            for (int m = 0; m < nbMachines; m++) {

                BoolVar[] frames = new BoolVar[instance.nbFrames[s]];

                for (int f = 0; f < instance.nbFrames[s]; f++) {
                    frames[f] = X[s][f][m];
                }

                model.max(Y[s][m], frames).post();
            }
        }

        for (int s = 0; s < nbScenes; s++) {
            for (int m = 0; m < nbMachines; m++) {

                model.ifThen(
                    model.arithm(Y[s][m], "=", 1),
                    model.arithm(ST[s][m], ">=", instance.arrivingTime[s])
                );
            }
        }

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

            IntVar completionTime = model.intVar(
                "completion_" + s,
                instance.arrivingTime[s],
                H
            );

            model.max(completionTime, ends).post();

            model.arithm(
                completionTime, "-", FT[s],
                "=", instance.arrivingTime[s]
            ).post();
        }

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

    public void buildModel() {
        createVariables();
        createConstraints();
        createObjective();
        configureSearch();
    }

    public void solve(String timeLimit) {

        Solver solver = model.getSolver();
        solver.limitTime(timeLimit);

        solution = new Solution(model);
        history.clear();

        System.out.println("=== Stratégie 3 : hints = " + hintStrategy
            + " | LNS = " + lnsStrategy
            + " | échecs/voisinage = " + lnsFailLimit
            + " | limite = " + timeLimit + " ===");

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

    private Path outputDir(String instanceName) throws IOException {
        Path dir = Path.of("results3", instanceName, hintStrategy + "__" + lnsStrategy);
        Files.createDirectories(dir);
        return dir;
    }

    public void saveSolution(String instanceName) throws IOException {

        if (solution == null || !solution.exists()) {
            System.out.println("No solution to save.");
            return;
        }

        try (PrintWriter writer = new PrintWriter(
                outputDir(instanceName).resolve("schedule.csv").toFile())) {

            writer.println("machine,scene,frame,type,start,end,duration");

            for (int s = 0; s < instance.nbScenes; s++) {
                for (int m = 0; m < instance.nbMachines; m++) {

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

    public void saveHistory(String instanceName) throws IOException {

        try (PrintWriter writer = new PrintWriter(
                outputDir(instanceName).resolve("history.csv").toFile())) {

            writer.println("time,objective");

            for (double[] point : history) {
                writer.println(point[0] + "," + point[1]);
            }
        }
    }

    private void configureSearch() {

        IntVar[] y = Arrays.stream(Y)
            .flatMap(Arrays::stream).toArray(IntVar[]::new);

        IntVar[] x = Arrays.stream(X)
            .flatMap(Arrays::stream)
            .flatMap(Arrays::stream).toArray(IntVar[]::new);

        IntVar[] st = Arrays.stream(ST)
            .flatMap(Arrays::stream).toArray(IntVar[]::new);

        IntVar[] s = Arrays.stream(S)
            .flatMap(Arrays::stream)
            .flatMap(Arrays::stream).toArray(IntVar[]::new);

        Solver solver = model.getSolver();

        solver.setSearch(
            Search.domOverWDegSearch(y),
            Search.intVarSearch(new DomOverWDeg<>(x, 0), new IntDomainMax(), x),
            Search.domOverWDegSearch(st),
            Search.domOverWDegSearch(s),
            Search.domOverWDegSearch(FT)
        );

        addHints(solver);

        FailCounter counter = new FailCounter(model, lnsFailLimit);

        switch (lnsStrategy) {
            case REVERSED_PROPAGATION_GUIDED:
                solver.setLNS(INeighborFactory.reversedPropagationGuided(x), counter);
                break;
            case BLACK_BOX:
            default:
                solver.setLNS(INeighborFactory.blackBox(x), counter);
                break;
        }
    }

    private void addHints(Solver solver) {

        long t0 = System.nanoTime();
        GreedyHint g = new GreedyHint(instance, hintStrategy);
        double ms = (System.nanoTime() - t0) / 1e6;

        for (int s = 0; s < instance.nbScenes; s++) {
            for (int m = 0; m < instance.nbMachines; m++) {

                boolean transferred = g.trStart[s][m] >= 0;

                hint(solver, Y[s][m], transferred ? 1 : 0);
                hint(solver, ST[s][m], transferred ? g.trStart[s][m] : 0);

                for (int f = 0; f < instance.nbFrames[s]; f++) {

                    boolean used = (g.machineOf[s][f] == m);

                    hint(solver, X[s][f][m], used ? 1 : 0);
                    hint(solver, S[s][f][m], used ? g.frameStart[s][f] : 0);
                }
            }
        }

        System.out.printf(Locale.US,
            "Hints %s : solution gloutonne = %.1f s (construite en %.2f ms)%n",
            hintStrategy, instance.toSeconds((int) g.totalFlowtime()), ms);
    }

    private static void hint(Solver solver, IntVar var, int value) {
        if (var.contains(value)) {
            solver.addHint(var, value);
        }
    }

    static final class GreedyHint {

        private final Instance inst;
        private final HintStrategy strategy;
        private final int nS;
        private final int nM;

        private final int[] transferFree;
        private final int[] computeFree;

        final int[][] trStart;
        final int[][] machineOf;
        final int[][] frameStart;
        final int[] completion;

        GreedyHint(Instance inst, HintStrategy strategy) {
            this.inst = inst;
            this.strategy = strategy;
            this.nS = inst.getNbScenes();
            this.nM = inst.getNbMachines();

            transferFree = new int[nM];
            computeFree = new int[nM];
            trStart = new int[nS][nM];
            machineOf = new int[nS][];
            frameStart = new int[nS][];
            completion = new int[nS];

            for (int s = 0; s < nS; s++) {
                Arrays.fill(trStart[s], -1);
                machineOf[s] = new int[inst.nbFrames[s]];
                frameStart[s] = new int[inst.nbFrames[s]];
                completion[s] = inst.arrivingTime[s];
            }

            build();
        }

        long totalFlowtime() {
            long total = 0;
            for (int s = 0; s < nS; s++) {
                total += completion[s] - inst.arrivingTime[s];
            }
            return total;
        }

        private void build() {

            Integer[] order = new Integer[nS];
            for (int s = 0; s < nS; s++) {
                order[s] = s;
            }
            Arrays.sort(order, Comparator.comparingInt(s -> inst.arrivingTime[s]));

            for (int s : order) {
                placeScene(s);
            }
        }

        private void placeScene(int s) {
            if (strategy == HintStrategy.FCFS_WHOLE) {
                int m = bestMachineForScene(s);
                for (int f = 0; f < inst.nbFrames[s]; f++) {
                    commit(s, f, m);
                }
            } else {
                for (int f = 0; f < inst.nbFrames[s]; f++) {
                    commit(s, f, bestMachineForFrame(s));
                }
            }
        }

        private int readyTime(int s, int m) {
            int start = (trStart[s][m] >= 0)
                ? trStart[s][m]
                : Math.max(inst.arrivingTime[s], transferFree[m]);
            return start + inst.transferDuration[s][m];
        }

        private int bestMachineForFrame(int s) {
            int best = -1;
            int bestEnd = Integer.MAX_VALUE;
            for (int m = 0; m < nM; m++) {
                int start = Math.max(computeFree[m], readyTime(s, m));
                int end = start + inst.treatmentFrame[s][m];
                boolean alreadyThere = trStart[s][m] >= 0;
                boolean bestAlreadyThere = best >= 0 && trStart[s][best] >= 0;
                if (end < bestEnd || (end == bestEnd && alreadyThere && !bestAlreadyThere)) {
                    best = m;
                    bestEnd = end;
                }
            }
            return best;
        }

        private int bestMachineForScene(int s) {
            int best = -1;
            long bestEnd = Long.MAX_VALUE;
            for (int m = 0; m < nM; m++) {
                int start = Math.max(computeFree[m], readyTime(s, m));
                long end = start + (long) inst.nbFrames[s] * inst.treatmentFrame[s][m];
                if (end < bestEnd) {
                    best = m;
                    bestEnd = end;
                }
            }
            return best;
        }

        private void commit(int s, int f, int m) {
            if (trStart[s][m] < 0) {
                trStart[s][m] = Math.max(inst.arrivingTime[s], transferFree[m]);
                transferFree[m] = trStart[s][m] + inst.transferDuration[s][m];
            }
            int start = Math.max(computeFree[m], trStart[s][m] + inst.transferDuration[s][m]);

            machineOf[s][f] = m;
            frameStart[s][f] = start;
            computeFree[m] = start + inst.treatmentFrame[s][m];
            completion[s] = Math.max(completion[s], computeFree[m]);
        }
    }
}