import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main2 {

    public static void main(String[] args) throws IOException {

        String instanceName = args.length == 0 ? "inst-5J-5N" : args[0];
        String orderName = args.length < 2 ? "byFrames" : args[1];
        String timeLimit = switch (instanceName) {
            case "inst-5J-5N" -> "120s";
            case "inst-10J-20N" -> "300s";
            case "inst-20J-50N" -> "600s";
            default -> throw new IllegalArgumentException("Unknown instance: " + instanceName);
        };
        System.out.println("Search by scene | " + orderName + " | " + instanceName
                + " | ALPHA=" + Instance.ALPHA + " | Time limit: " + timeLimit);

        Instance instance = DataLoader.load("data/" + instanceName);

        SchedulingModel2 scheduling = new SchedulingModel2(instance);

        scheduling.buildModel(orderName);
        scheduling.solve(timeLimit);
        scheduling.displaySolution();
        Path folder = createRunFolder(instanceName, orderName);
        scheduling.saveSolution(folder);
        scheduling.saveHistory(folder);
        System.out.println("Results: " + folder);
    }

    // Keep previous experiments, including the original natural-order run.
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
