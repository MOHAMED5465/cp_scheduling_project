import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.Task;
import org.chocosolver.solver.Solution;
import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.search.strategy.selectors.variables.DomOverWDeg;
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainMax;
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainMin;
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainRandom;
import org.chocosolver.solver.search.limits.FailCounter;
import org.chocosolver.solver.search.strategy.selectors.variables.Random;
public class SchedulingModel1 {

    private  Instance instance;
    private Model model ;
    private BoolVar[][][] X;
    private BoolVar[][] Y;
    private IntVar[][] ST;
    private IntVar[][][] S;
    private IntVar[] FT;
    private IntVar objective;
    private Solution solution;  
    private final List<double[]> history = new ArrayList<>();

    public SchedulingModel1(Instance instance) {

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

    public void buildModel() {
        createVariables();
        createConstraints();
        createObjective();
        configureSearch();
        configureWarmStart();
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

    public void saveSolution(String instanceName) throws IOException {

        if (solution == null || !solution.exists()) {
            System.out.println("No solution to save.");
            return;
        }

        Files.createDirectories(Path.of("results1", instanceName));

        try (PrintWriter writer = new PrintWriter(
                "results1/" + instanceName + "/schedule.csv")) {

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

    public void saveHistory(String instanceName) throws IOException {

        Files.createDirectories(Path.of("results1", instanceName));

        try (PrintWriter writer = new PrintWriter(
                "results1/" + instanceName + "/history.csv")) {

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
            Search.intVarSearch(
                new DomOverWDeg<>(y, 0),
                v -> selectValue(v, 0),
                y
            ),
            Search.intVarSearch(
                new DomOverWDeg<>(x, 0),
                v -> selectValue(v, 1),
                x
            ),
            Search.domOverWDegSearch(st),
            Search.domOverWDegSearch(s),
            Search.domOverWDegSearch(FT)
        );

        solver.setLubyRestart(
            100, new FailCounter(model, 100), 10000
        );

        solver.setNoGoodRecordingFromRestarts();
    }

    private void configureWarmStart() {

        int nbScenes = instance.nbScenes;
        int nbMachines = instance.nbMachines;

        // Current processing load of each machine
        int[] load = new int[nbMachines];

        // Suggested transfers and frame assignments
        int[][] greedyY = new int[nbScenes][nbMachines];
        int[][][] greedyX = new int[nbScenes][][];

        for (int s = 0; s < nbScenes; s++) {

            greedyX[s] = new int[instance.nbFrames[s]][nbMachines];

            for (int f = 0; f < instance.nbFrames[s]; f++) {

                int bestMachine = 0;
                int bestScore = Integer.MAX_VALUE;

                // Evaluate each machine
                for (int m = 0; m < nbMachines; m++) {

                    int score = load[m]
                        + instance.treatmentFrame[s][m]
                        + (1 - greedyY[s][m])
                        * instance.transferDuration[s][m];

                    if (score < bestScore) {
                        bestScore = score;
                        bestMachine = m;
                    }
                }

                // Assign the frame and activate the transfer
                greedyX[s][f][bestMachine] = 1;
                greedyY[s][bestMachine] = 1;

                // Update machine load
                load[bestMachine] += instance.treatmentFrame[s][bestMachine];
            }
        }

        // Add hints to the solver
        Solver solver = model.getSolver();

        for (int s = 0; s < nbScenes; s++) {
            for (int m = 0; m < nbMachines; m++) {

                solver.addHint(Y[s][m], greedyY[s][m]);

                for (int f = 0; f < instance.nbFrames[s]; f++) {
                    solver.addHint(X[s][f][m], greedyX[s][f][m]);
                }
            }
        }
    }

    private int selectValue(IntVar var, int defaultValue) {

        // Prefer the value from the best known solution
        if (solution != null && solution.exists()) {

            int bestValue = solution.getIntVal(var);

            if (var.contains(bestValue)) {
                return bestValue;
            }
        }

        // Default value selection
        return var.contains(defaultValue)
            ? defaultValue
            : var.getLB();
    }

}
