public class Machine {

    public final int id;
    public final double bandwidth;
    public final double computationNodes;

    public Machine(int id, double bandwidth, double computationNodes) {
        this.id = id;
        this.bandwidth = bandwidth;
        this.computationNodes = computationNodes;
    }

    @Override
    public String toString() {
        return "Machine " + id
                + " | Bandwidth: " + bandwidth
                + " | Computation coefficient: " + computationNodes;
    }
}