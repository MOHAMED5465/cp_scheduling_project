import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main2 {

    public static void main(String[] args) throws IOException {

        // The third argument selects the hint. Omit it for the baseline.
        if (args.length == 0) {
            args = new String[]{"inst-20J-50N", "byWorkload","frameGreedy"};
        }
        String instanceName = args[0];
        String orderName = "byArrival";
        if (args.length >= 2) {
            orderName = args[1];
        }

        if (args.length > 3) {
            throw new IllegalArgumentException("Usage: Main2 <instance> <order> [greedy|frameGreedy]");
        }
        String hintMode = "none";
        if (args.length == 3) {
            hintMode = args[2];
        }
        String runName = orderName;
        if (!hintMode.equals("none")) {
            runName = orderName + "-" + hintMode;
        }

        String timeLimit = switch (instanceName) {
            case "inst-5J-5N" -> "120s";
            case "inst-10J-20N" -> "300s";
            case "inst-20J-50N" -> "600s";
            default -> throw new IllegalArgumentException("Unknown instance: " + instanceName);
        };
        System.out.println("Search by scene | " + runName + " | " + instanceName
                + " | ALPHA=" + Instance.ALPHA + " | Time limit: " + timeLimit);

        Instance instance = DataLoader.load("data/" + instanceName);

        SchedulingModel2 scheduling = new SchedulingModel2(instance);

        scheduling.buildModel(orderName, hintMode);
        scheduling.solve(timeLimit);
        scheduling.displaySolution();
        Path folder = createRunFolder(instanceName, runName);
        scheduling.saveSolution(folder);
        scheduling.saveHistory(folder);
        System.out.println("Results: " + folder);
    }

    // Keep previous experiments when repeating a run.
    private static Path createRunFolder(String instanceName, String orderName) throws IOException {
        Path root = Files.createDirectories(Path.of("results2", instanceName, "alpha-" + Instance.ALPHA));
        Path folder = root.resolve(orderName);
        int run = 2;
        while (Files.exists(folder)) {
            folder = root.resolve(orderName + "-" + run++);
        }
        return Files.createDirectory(folder);
    }
}
