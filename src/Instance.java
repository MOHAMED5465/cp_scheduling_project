import java.util.List;

public class Instance {

    public final List<Machine> machines;
    public final List<Scene> scenes;

    public Instance(List<Machine> machines, List<Scene> scenes) {
        this.machines = List.copyOf(machines);
        this.scenes = List.copyOf(scenes);
    }

    public int getNbMachines() {
        return machines.size();
    }

    public int getNbScenes() {
        return scenes.size();
    }

    // Transfer duration of scene j to machine m
    public double getTransferDuration(int j, int m) {
        return scenes.get(j).sceneSize
                / machines.get(m).bandwidth;
    }

    // Processing duration of one frame of scene j on machine m
    public double getProcessingDuration(int j, int m) {
        return scenes.get(j).frameDuration
                * machines.get(m).computationNodes;
    }

    public void display() {

        System.out.println("Number of machines: " + getNbMachines());
        System.out.println("Number of scenes: " + getNbScenes());

        System.out.println("\n--- Machines ---");

        for (Machine machine : machines) {
            System.out.println(machine);
        }

        System.out.println("\n--- Scenes ---");

        for (Scene scene : scenes) {
            System.out.println(scene);
        }
    }
}
