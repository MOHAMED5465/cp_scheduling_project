
import java.util.List;

public class Instance {

    public static final int ALPHA = 10;

    // Original data
    public final List<Machine> machines;
    public final List<Scene> scenes;

    // Problem dimensions
    public final int nbMachines;
    public final int nbScenes;

    // Model parameters
    public final int[] nbFrames;
    public final int[] arrivingTime;
    public final int[][] transferDuration;
    public final int[][] treatmentFrame;

    // Time horizon
    public final int H;

    public Instance(List<Machine> machines, List<Scene> scenes) {

        this.machines = List.copyOf(machines);
        this.scenes = List.copyOf(scenes);

        this.nbMachines = machines.size();
        this.nbScenes = scenes.size();

        this.nbFrames = new int[nbScenes];
        this.arrivingTime = new int[nbScenes];

        this.transferDuration = new int[nbScenes][nbMachines];
        this.treatmentFrame = new int[nbScenes][nbMachines];

        computeParameters();

        this.H = computeHorizon();
    }

    // Compute discretized model parameters
    private void computeParameters() {

        for (int s = 0; s < nbScenes; s++) {

            Scene scene = scenes.get(s);

            nbFrames[s] = scene.nbFrames;

            arrivingTime[s] = (int) Math.ceil(
                ALPHA * scene.arrivingTime
            );

            for (int m = 0; m < nbMachines; m++) {

                Machine machine = machines.get(m);

                transferDuration[s][m] = (int) Math.ceil(
                    ALPHA * scene.sceneSize
                    / machine.bandwidth
                );

                treatmentFrame[s][m] = (int) Math.ceil(
                    ALPHA * scene.frameDuration
                    * machine.computationNodes
                );
            }
        }
    }

    // Compute the time horizon
    private int computeHorizon() {

        int maxArrival = 0;
        long totalTransfer = 0;
        long totalTreatment = 0;

        for (int s = 0; s < nbScenes; s++) {

            maxArrival = Math.max(
                maxArrival, arrivingTime[s]
            );

            int maxTreatment = 0;

            for (int m = 0; m < nbMachines; m++) {

                totalTransfer += transferDuration[s][m];

                maxTreatment = Math.max(
                    maxTreatment, treatmentFrame[s][m]
                );
            }

            totalTreatment += (long) nbFrames[s] * maxTreatment;
        }

        return Math.toIntExact(
            maxArrival + totalTransfer + totalTreatment
        );
    }

    // Convert discrete time to seconds
    public double toSeconds(int time) {
        return (double) time / ALPHA;
    }

    public int getNbMachines() {
        return nbMachines;
    }

    public int getNbScenes() {
        return nbScenes;
    }

    public int getTransferDuration(int s, int m) {
        return transferDuration[s][m];
    }

    public int getProcessingDuration(int s, int m) {
        return treatmentFrame[s][m];
    }

    // Display original data
    public void display() {

        System.out.println("Number of machines: " + nbMachines);
        System.out.println("Number of scenes: " + nbScenes);

        System.out.println("\n--- Machines ---");

        for (Machine machine : machines) {
            System.out.println(machine);
        }

        System.out.println("\n--- Scenes ---");

        for (Scene scene : scenes) {
            System.out.println(scene);
        }
    }

    // Display discretized model parameters
    public void displayParameters() {

        System.out.println("\n--- Model parameters ---");
        System.out.println("Alpha: " + ALPHA);
        System.out.println("Horizon: " + H);
        System.out.println("Horizon (seconds): " + toSeconds(H));

        for (int s = 0; s < nbScenes; s++) {

            System.out.println("\nScene " + s);
            System.out.println("Number of frames: " + nbFrames[s]);
            System.out.println("Arrival time: " + arrivingTime[s]);

            for (int m = 0; m < nbMachines; m++) {

                System.out.println(
                    "Machine " + m
                    + " | Transfer: " + transferDuration[s][m]
                    + " | Treatment: " + treatmentFrame[s][m]
                );
            }
        }
    }
}
