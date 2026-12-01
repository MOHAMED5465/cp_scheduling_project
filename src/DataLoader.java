import java.io.*;
import java.nio.file.*;
import java.util.*;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public class DataLoader {

    // Load machines from the CSV file
    public static List<Machine> loadMachines(String filePath)
            throws IOException {

        List<Machine> machines = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(
                Path.of(filePath))) {

            // Skip the header
            reader.readLine();

            String line;
            int id = 0;

            while ((line = reader.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                String[] values = line.split(",");

                double bandwidth = Double.parseDouble(values[0]);
                double computationNodes = Double.parseDouble(values[1]);

                machines.add(
                    new Machine(id, bandwidth, computationNodes)
                );

                id++;
            }
        }

        return machines;
    }

    // Load scenes from the JSON file
    public static List<Scene> loadScenes(String filePath)
            throws IOException {

        List<Scene> scenes = new ArrayList<>();
        Gson gson = new Gson();

        try (Reader reader = Files.newBufferedReader(
                Path.of(filePath))) {

            JsonArray array = gson.fromJson(reader, JsonArray.class);

            for (int i = 0; i < array.size(); i++) {

                JsonObject obj = array.get(i).getAsJsonObject();

                int id = obj.get("id_scene").getAsInt();
                int nbFrames = obj.get("nb_frames").getAsInt();
                double frameDuration = obj.get("frame_duration").getAsDouble();
                double sceneSize = obj.get("scene_size").getAsDouble();
                double arrivingTime = obj.get("arriving_time").getAsDouble();

                scenes.add(new Scene(
                    id,
                    nbFrames,
                    frameDuration,
                    sceneSize,
                    arrivingTime
                ));
            }
        }

        return scenes;
    }

    // Load a complete problem instance
    public static Instance load(String directory)
            throws IOException {

        List<Machine> machines = loadMachines(
            Path.of(directory, "infrastructure.csv").toString()
        );

        List<Scene> scenes = loadScenes(
            Path.of(directory, "jobs.json").toString()
        );

        return new Instance(machines, scenes);
    }
}