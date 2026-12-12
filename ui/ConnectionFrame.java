package ui;

import model.Message;
import rmi.ChatServiceImpl;
import rmi.RMIManager;
import ui.ConnectionFrame.RoundedPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.net.InetAddress;

public class ConnectionFrame extends JFrame implements ChatServiceImpl.ChatListener {

    private JTextField txtUsername, txtLocalIp, txtLocalPort;
    private JTextField txtRemoteIp, txtRemotePort;
    private JButton btnStartService, btnConnect;
    private JLabel lblStatus;

    private RMIManager rmiManager;
    private boolean serviceStarted = false;

    // Palette professionnelle "Midnight Slate & Indigo"
    private final Color BG_MAIN = new Color(11, 15, 25);       // Fond très sombre
    private final Color CARD_BG = new Color(20, 27, 45);       // Fond des cartes
    private final Color INPUT_BG = new Color(30, 41, 59);      // Fond des champs
    private final Color BORDER_COLOR = new Color(51, 65, 85);  // Bordure subtile
    private final Color TEXT_PRIMARY = new Color(248, 250, 252);
    private final Color TEXT_SECONDARY = new Color(148, 163, 184);
    private final Color ACCENT_PRIMARY = new Color(99, 102, 241); // Indigo moderne
    private final Color ACCENT_SUCCESS = new Color(16, 185, 129); // Vert émeraude

    public ConnectionFrame() {
        rmiManager = new RMIManager();
        initUI();
    }

    // Constructeur 2 : Retour après déconnexion (réutilise le service RMI déjà actif)
    public ConnectionFrame(RMIManager existingManager, String username, String localIp, int localPort) {
        this.rmiManager = existingManager;
        this.serviceStarted = true;
        initUI();

        // On met à jour le listener du service local vers cette fenêtre
        this.rmiManager.getLocalService().setListener(this);

        // On pré-remplit et verrouille la section locale déjà démarrée
        txtUsername.setText(username);
        txtUsername.setEnabled(false);
        txtLocalIp.setText(localIp);
        txtLocalIp.setEnabled(false);
        txtLocalPort.setText(String.valueOf(localPort));
        txtLocalPort.setEnabled(false);
        txtRemoteIp.setText(existingManager.getLastRemoteIp());
        txtRemotePort.setText(String.valueOf(existingManager.getLastRemotePort()));


        btnStartService.setEnabled(false);
        btnStartService.setBackground(new Color(51, 65, 85));
        btnConnect.setEnabled(true);

        lblStatus.setText("● Registre actif sur " + localIp + ":" + localPort + " — Prêt à se reconnecter");
        lblStatus.setForeground(ACCENT_SUCCESS);
    }


    private void initUI() {
        setTitle("RMI PeerChat — Configuration Réseau");
        setSize(500, 620);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(BG_MAIN);
        mainPanel.setBorder(new EmptyBorder(25, 30, 25, 30));

        // --- EN-TÊTE ---
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 4));
        header.setBackground(BG_MAIN);
        header.setMaximumSize(new Dimension(440, 55));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("RMI PeerChat");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Messagerie instantanée décentralisée Peer-to-Peer");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(TEXT_SECONDARY);

        header.add(title);
        header.add(subtitle);
        mainPanel.add(header);
        mainPanel.add(Box.createVerticalStrut(20));

        // --- CARTE 01 : NŒUD LOCAL ---
        RoundedPanel cardLocal = new RoundedPanel(16, CARD_BG);
        cardLocal.setLayout(new BoxLayout(cardLocal, BoxLayout.Y_AXIS));
        cardLocal.setBorder(new EmptyBorder(16, 18, 18, 18));
        cardLocal.setMaximumSize(new Dimension(440, 220));
        cardLocal.setAlignmentX(Component.LEFT_ALIGNMENT);

        cardLocal.add(createSectionTitle("01 • CONFIGURATION DU NŒUD LOCAL"));
        cardLocal.add(Box.createVerticalStrut(12));

        txtUsername = createStyledTextField("");
        cardLocal.add(createLabeledInput("Nom d'utilisateur", txtUsername));
        cardLocal.add(Box.createVerticalStrut(10));

        JPanel localRow = new JPanel(new GridLayout(1, 2, 12, 0));
        localRow.setOpaque(false);
        localRow.setMaximumSize(new Dimension(404, 58));
        localRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtLocalIp = createStyledTextField(getRealLocalIp());
        txtLocalPort = createStyledTextField("1099");
        localRow.add(createLabeledInput("Adresse IP locale", txtLocalIp));
        localRow.add(createLabeledInput("Port RMI local", txtLocalPort));
        cardLocal.add(localRow);
        cardLocal.add(Box.createVerticalStrut(14));

        btnStartService = createStyledButton("Démarrer le service RMI", ACCENT_PRIMARY);
        btnStartService.addActionListener(e -> handleStartService());
        cardLocal.add(btnStartService);

        mainPanel.add(cardLocal);
        mainPanel.add(Box.createVerticalStrut(18));

        // --- CARTE 02 : PAIR DISTANT ---
        RoundedPanel cardRemote = new RoundedPanel(16, CARD_BG);
        cardRemote.setLayout(new BoxLayout(cardRemote, BoxLayout.Y_AXIS));
        cardRemote.setBorder(new EmptyBorder(16, 18, 18, 18));
        cardRemote.setMaximumSize(new Dimension(440, 165));
        cardRemote.setAlignmentX(Component.LEFT_ALIGNMENT);

        cardRemote.add(createSectionTitle("02 • CONNEXION AU PAIR DISTANT"));
        cardRemote.add(Box.createVerticalStrut(12));

        JPanel remoteRow = new JPanel(new GridLayout(1, 2, 12, 0));
        remoteRow.setOpaque(false);
        remoteRow.setMaximumSize(new Dimension(404, 58));
        remoteRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtRemoteIp = createStyledTextField("127.0.0.1");
        txtRemotePort = createStyledTextField("1100");
        remoteRow.add(createLabeledInput("Adresse IP distante", txtRemoteIp));
        remoteRow.add(createLabeledInput("Port RMI distant", txtRemotePort));
        cardRemote.add(remoteRow);
        cardRemote.add(Box.createVerticalStrut(14));

        btnConnect = createStyledButton("Établir la connexion P2P", ACCENT_SUCCESS);
        btnConnect.setEnabled(false);
        btnConnect.addActionListener(e -> handleConnect());
        cardRemote.add(btnConnect);

        mainPanel.add(cardRemote);
        mainPanel.add(Box.createVerticalStrut(18));

        // --- BARRE D'ÉTAT ---
        RoundedPanel statusBar = new RoundedPanel(12, CARD_BG);
        statusBar.setLayout(new FlowLayout(FlowLayout.LEFT, 14, 10));
        statusBar.setMaximumSize(new Dimension(440, 42));
        statusBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblStatus = new JLabel("● Service local inactif");
        lblStatus.setForeground(new Color(251, 191, 36));
        lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 12));
        statusBar.add(lblStatus);

        mainPanel.add(statusBar);
        add(mainPanel);
    }

    private void handleStartService() {
        String username = txtUsername.getText().trim();
        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Veuillez saisir votre nom d'utilisateur.", "Champ requis", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String ip = txtLocalIp.getText().trim();
        int port;
        try {
            port = Integer.parseInt(txtLocalPort.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Le port local doit être un nombre.", "Erreur", JOptionPane.ERROR_MESSAGE);
            return;
        }

        new Thread(() -> {
            try {
                rmiManager.startLocalService(txtUsername.getText().trim(), ip, port, this);
                serviceStarted = true;

                SwingUtilities.invokeLater(() -> {
                    lblStatus.setText("● Registre actif sur " + ip + ":" + port + " — En attente...");
                    lblStatus.setForeground(ACCENT_SUCCESS);
                    btnStartService.setEnabled(false);
                    btnStartService.setBackground(new Color(51, 65, 85));
                    txtLocalIp.setEnabled(false);
                    txtLocalPort.setEnabled(false);
                    txtUsername.setEnabled(false);
                    btnConnect.setEnabled(true);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this, "Erreur démarrage RMI : " + ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE)
                );
            }
        }).start();
    }

    private void handleConnect() {
        if (!serviceStarted) return;

        String myName = txtUsername.getText().trim();
        String myIp = txtLocalIp.getText().trim();
        int myPort = Integer.parseInt(txtLocalPort.getText().trim());
        String remoteIp = txtRemoteIp.getText().trim();
        int remotePort;

        try {
            remotePort = Integer.parseInt(txtRemotePort.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Le port distant doit être un nombre.", "Erreur", JOptionPane.ERROR_MESSAGE);
            return;
        }

        lblStatus.setText("● Recherche du pair distant...");
        lblStatus.setForeground(new Color(56, 189, 248));

        new Thread(() -> {
            try {
                String remoteName = rmiManager.connectToRemote(remoteIp, remotePort, myName, myIp, myPort);
                SwingUtilities.invokeLater(() -> openChatWindow(myName, remoteName));
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    lblStatus.setText("● Échec : pair distant introuvable");
                    lblStatus.setForeground(new Color(248, 113, 113));
                    JOptionPane.showMessageDialog(this, "Impossible de joindre le correspondant :\n" + ex.getMessage(), "Erreur RMI", JOptionPane.ERROR_MESSAGE);
                });
            }
        }).start();
    }

    @Override
    public void onRemoteConnected(String remoteUsername, String remoteIp, int remotePort) {
        new Thread(() -> {
            try {
                if (rmiManager.getRemoteServices().isEmpty()) {
                    String myName = txtUsername.getText().trim();
                    String myIp = txtLocalIp.getText().trim();
                    int myPort = Integer.parseInt(txtLocalPort.getText().trim());
                    rmiManager.connectToRemote(remoteIp, remotePort, myName, myIp, myPort);
                }
                SwingUtilities.invokeLater(() -> openChatWindow(txtUsername.getText().trim(), remoteUsername));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private boolean chatOpened = false;

    private synchronized void openChatWindow(String myName, String peerDisplay) {
        if (chatOpened) return; // Empêche d'ouvrir deux fenêtres de chat !
        chatOpened = true;
        ChatFrame chatFrame = new ChatFrame(myName, peerDisplay, rmiManager);
        chatFrame.setVisible(true);
        this.dispose();
    }

    @Override
    public void onMessageReceived(Message message) {}

    @Override
    public void onRemoteDisconnected(String remoteUsername) {}
    // --- COMPOSANTS PERSONNALISÉS ---
    private JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(new Color(129, 140, 248));
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }
    private JTextField createStyledTextField(String defaultText) {
        JTextField tf = new JTextField(defaultText);
        tf.setBackground(INPUT_BG);
        tf.setForeground(TEXT_PRIMARY);
        tf.setCaretColor(TEXT_PRIMARY);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tf.setBorder(BorderFactory.createCompoundBorder(
           BorderFactory.createLineBorder(BORDER_COLOR, 1),
           BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        return tf;
    }
    private JPanel createLabeledInput(String labelText, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(404, 58));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lbl = new JLabel(labelText);
        lbl.setForeground(TEXT_SECONDARY);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        panel.add(lbl, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }
    private JButton createStyledButton(String text, Color bg) {
        JButton btn = new JButton(text) {
           @Override
           protected void paintComponent(Graphics g) {
               Graphics2D g2 = (Graphics2D) g.create();
               g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
               g2.setColor(isEnabled() ? getBackground() : new Color(51, 65, 85));
               g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
               super.paintComponent(g2);
               g2.dispose();
            }
        };
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setMaximumSize(new Dimension(404, 40));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private String getRealLocalIp() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }

    // Panneau à coins arrondis
    static class RoundedPanel extends JPanel {
        private int radius;
        private Color bgColor;
        public RoundedPanel(int radius, Color bgColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            setOpaque(false);
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bgColor);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));
            g2.dispose();
            super.paintComponent(g);
        }
    }
}