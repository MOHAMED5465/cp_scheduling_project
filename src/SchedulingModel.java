import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.BoolVar;
public class SchedulingModel {

    private final Instance instance;
    private final Model model;
    private BoolVar[][][] X;
    private BoolVar[][] Y;
    private BoolVar[][] ST;
    private BoolVar[][][] S;
    private BoolVar[] flowTime;
    public SchedulingModel(Instance instance) {

        this.instance = instance;
        this.model = new Model("Scene Scheduling");
    }

    private void createVariables() {
        // TODO: Define decision variables
        int nbMachines = instance.getNbMachines();
        int nbScenes = instance.getNbScenes();

        X = new BoolVar[nbScenes][][];
        for (int s = 0; s < nbScenes; s++) {

            X[s] = model.boolVarMatrix(
                "x_" + s,
                instance.nbFrames[s],
                nbMachines
            );
        }
        Y = new BoolVar[nbScenes][nbMachines];
        ST = new BoolVar[nbScenes][nbMachines];
        S = new BoolVar[nbScenes][][];
                for (int s = 0; s < nbScenes; s++) {

            S[s] = model.boolVarMatrix(
                "s_" + s,
                instance.nbFrames[s],
                nbMachines
            );
        }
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
