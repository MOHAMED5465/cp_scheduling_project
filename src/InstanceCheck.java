public class InstanceCheck {
    public static void main(String[] args) throws Exception {
        Instance instance = DataLoader.load("data/inst-5J-5N");
//Données brutes
        instance.display();
// Paramètres convertis en temps entier, et borne supérieure H
        instance.displayParameters();
    }
}