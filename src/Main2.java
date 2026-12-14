import java.io.IOException;

public class Main2 {

    public static void main(String[] args) throws IOException {

        String instanceName = "inst-5J-5N";
        String timeLimit = "120s";

        Instance instance = DataLoader.load("data/" + instanceName);

        SchedulingModel2 scheduling = new SchedulingModel2(instance);

        scheduling.buildModel();
        scheduling.solve(timeLimit);
        scheduling.displaySolution();
        scheduling.saveSolution(instanceName);
        scheduling.saveHistory(instanceName);
    }
}