import java.io.IOException;

public class Main1 {

    public static void main(String[] args) throws IOException {

        String instanceName = "inst-20J-50N";
        String timeLimit = "600s";

        Instance instance = DataLoader.load("data/" + instanceName);

        SchedulingModel1 scheduling = new SchedulingModel1(instance);

        scheduling.buildModel();
        scheduling.solve(timeLimit);
        scheduling.displaySolution();
        scheduling.saveSolution(instanceName);
        scheduling.saveHistory(instanceName);
    }
}