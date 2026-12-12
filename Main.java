import javax.swing.SwingUtilities;
import ui.ConnectionFrame;

public class Main {
    public static void main(String[] args) {
        // Lancement sécurisé dans le thread graphique de Swing (EDT)
        SwingUtilities.invokeLater(() -> {
            ConnectionFrame frame = new ConnectionFrame();
            frame.setVisible(true);
        });
    }
}
