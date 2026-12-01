import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.variables.IntVar;

public class SchedulingModel {

    private final Instance instance;
    private final Model model;

    public SchedulingModel(Instance instance) {

        this.instance = instance;
        this.model = new Model("Scene Scheduling");
    }

    private void createVariables() {
        // TODO: Define decision variables
    }

    private void createConstraints() {
        // TODO: Define scheduling constraints
    }

    private void createObjective() {
        // TODO: Minimize total flowtime
    }

    public void buildModel() {
        createVariables();
        createConstraints();
        createObjective();
    }

    public void solve() {
        // TODO: Run optimization and retrieve the solution
    }

    public void displaySolution() {
        // TODO: Display the scheduling solution
    }
}
