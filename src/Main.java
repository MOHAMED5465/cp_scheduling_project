public class Main {
    public static void main(String[] args) {

        Instance instance = DataLoader.load("data/inst-5J-5N");

        SchedulingModel model = new SchedulingModel(instance);

        model.solve();

        model.displaySolution();
    }
}