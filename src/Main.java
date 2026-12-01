import java.io.IOException;

public class Main {

    public static void main(String[] args) throws IOException {

        // Load the instance
        Instance instance = DataLoader.load("data/inst-5J-5N");

        // Display instance data
        instance.display();

        // Test duration calculations
        System.out.println("\n--- Duration test ---");

        System.out.println("Transfer duration: "
                + instance.getTransferDuration(0, 0));

        System.out.println("Processing duration: "
                + instance.getProcessingDuration(0, 0));
    }
}