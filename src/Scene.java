public class Scene {

    public final int id;
    public final int nbFrames;
    public final double frameDuration;
    public final double sceneSize;
    public final double arrivingTime;

    public Scene(int id, int nbFrames, double frameDuration,
                 double sceneSize, double arrivingTime) {

        this.id = id;
        this.nbFrames = nbFrames;
        this.frameDuration = frameDuration;
        this.sceneSize = sceneSize;
        this.arrivingTime = arrivingTime;
    }

    @Override
    public String toString() {
        return "Scene " + id
                + " | Frames: " + nbFrames
                + " | Frame duration: " + frameDuration
                + " | Size: " + sceneSize
                + " | Arrival time: " + arrivingTime;
    }
}
