import java.io.IOException;

public class Main3 {

    public static void main(String[] args) throws IOException {

        

        String instanceName = "inst-20J-50N";

        String timeLimit = "120s";

        SchedulingModel3.HintStrategy hint = SchedulingModel3.HintStrategy.FCFS_ECT;

        SchedulingModel3.LnsStrategy lns = SchedulingModel3.LnsStrategy.BLACK_BOX;

        
        int lnsFailLimit = 100;

        Instance instance = DataLoader.load("data/" + instanceName);

        SchedulingModel3 scheduling =
            new SchedulingModel3(instance, hint, lns, lnsFailLimit);

        scheduling.buildModel();
        scheduling.solve(timeLimit);
        scheduling.displaySolution();
        scheduling.saveSolution(instanceName);
        scheduling.saveHistory(instanceName);
    }
}