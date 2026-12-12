package ui;

import java.nio.file.Files;
import java.io.FileWriter;
import java.io.PrintWriter;

import model.Message;
import rmi.ChatServiceImpl;
import rmi.RMIManager;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class ChatFrame extends JFrame implements ChatServiceImpl.ChatListener {

    private String myUsername;
    private String remoteUsername;
    private RMIManager rmiManager;

    private JPanel messagesContainer;
    private JScrollPane scrollPane;
    private JTextField txtMessage;
    private JButton btnSend, btnDisconnect, btnAddPeer;   // <-- btnAddPeer promu en attribut
    private JLabel lblStatus;
    private JLabel lblPeer;   // <-- promu en attribut de classe

    private AvatarPanel remoteAvatar;
    private AvatarPanel myAvatar;

    // Stockage des bulles par ID de message pour pouvoir les modifier/supprimer
    private Map<String, MessageBubbleUI> messageUIMap = new HashMap<>();

    // Timers pour l'animation "..." et la détection de fin de frappe
    private Timer typingStopTimer;
    private Timer typingDotsTimer;
    private int dotCount = 0;
    private boolean isRemoteTyping = false;

    // Palette de couleurs
    private final Color BG_DARK = new Color(15, 23, 42);
    private final Color HEADER_BG = new Color(30, 41, 59);
    private final Color BUBBLE_SENT = new Color(37, 99, 235);
    private final Color BUBBLE_RECEIVED = new Color(51, 65, 85);
    private final Color TEXT_WHITE = new Color(248, 250, 252);
    private final Color BTN_RED = new Color(220, 38, 38);
    private final Color SCROLLBAR_THUMB = new Color(71, 85, 105);

    public ChatFrame(String myUsername, String remoteUsername, RMIManager rmiManager) {
        this.myUsername = myUsername;
        this.remoteUsername = remoteUsername;
        this.rmiManager = rmiManager;

        this.rmiManager.getLocalService().setListener(this);
        initTimers();
        initUI();

        for (Message oldMsg : rmiManager.getMessageHistory()) {
            boolean isMine = oldMsg.getSender().equals(myUsername);
            addMessageBubble(oldMsg, isMine);
        }
    }

    private void initTimers() {
        // Coupe l'état "en train d'écrire" après 1.5s sans toucher au clavier
        typingStopTimer = new Timer(1500, e -> sendTypingStatus(false));
        typingStopTimer.setRepeats(false);

        // Anime les points ".", "..", "..." chez le destinataire
        typingDotsTimer = new Timer(400, e -> {
            if (isRemoteTyping) {
                dotCount = (dotCount % 3) + 1;
                String dots = ".".repeat(dotCount);
                lblStatus.setText("● " + remoteUsername + " écrit" + dots);
                lblStatus.setForeground(new Color(56, 189, 248));
            }
        });
    }

    private void initUI() {
        setTitle("Java RMI Chat — " + myUsername);
        setSize(680, 650);   // <-- élargi à 680px pour éviter le texte coupé
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // --- 1. EN-TÊTE ---
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(HEADER_BG);
        headerPanel.setBorder(new EmptyBorder(12, 18, 12, 18));

        JPanel leftHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftHeader.setBackground(HEADER_BG);

        // Avatar du correspondant
        remoteAvatar = new AvatarPanel(remoteUsername, BUBBLE_SENT);

        JPanel infoPanel = new JPanel(new GridLayout(2, 1));
        infoPanel.setBackground(HEADER_BG);

        lblPeer = new JLabel(remoteUsername);   // <-- attribut de classe
        lblPeer.setForeground(TEXT_WHITE);
        lblPeer.setFont(new Font("SansSerif", Font.BOLD, 16));

        lblStatus = new JLabel("● En ligne");
        lblStatus.setForeground(new Color(16, 185, 129));
        lblStatus.setFont(new Font("SansSerif", Font.PLAIN, 12));

        infoPanel.add(lblPeer);
        infoPanel.add(lblStatus);

        leftHeader.add(remoteAvatar);
        leftHeader.add(infoPanel);

        // Côté droit : Mon Avatar cliquable (pour changer photo) + Bouton Déconnexion
        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightHeader.setBackground(HEADER_BG);

        myAvatar = new AvatarPanel(myUsername, new Color(16, 185, 129));
        myAvatar.setToolTipText("Cliquez pour changer votre photo de profil");
        myAvatar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        myAvatar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                chooseProfilePicture();
            }
        });

        btnDisconnect = createRoundedButton("Déconnexion", BTN_RED);
        btnDisconnect.addActionListener(e -> handleDisconnect());

        // Bouton pour ajouter un participant (Discussion de groupe) -- promu en attribut
        btnAddPeer = createRoundedButton("+ Groupe", new Color(51, 65, 85));
        btnAddPeer.setToolTipText("Ajouter un participant à la discussion de groupe");
        btnAddPeer.addActionListener(e -> handleAddGroupPeer());

        // Bouton pour consulter les membres et gérer les admins
        JButton btnMembers = createRoundedButton("👥 Membres", new Color(51, 65, 85));
        btnMembers.setToolTipText("Voir les membres et gérer les administrateurs");
        btnMembers.addActionListener(e -> handleShowMembersAndAdmins());

        // Bouton pour consulter l'historique local sauvegardé sur le disque
        JButton btnHistory = createRoundedButton("📜", new Color(51, 65, 85));
        btnHistory.setToolTipText("Consulter l'historique local sauvegardé");
        btnHistory.addActionListener(e -> handleViewLocalHistory());

        rightHeader.add(btnAddPeer);
        rightHeader.add(btnMembers);
        rightHeader.add(btnHistory);
        rightHeader.add(myAvatar);
        rightHeader.add(btnDisconnect);

        headerPanel.add(leftHeader, BorderLayout.WEST);
        headerPanel.add(rightHeader, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        // --- 2. ZONE CENTRALE DES MESSAGES ---
        messagesContainer = new JPanel();
        messagesContainer.setLayout(new BoxLayout(messagesContainer, BoxLayout.Y_AXIS));
        messagesContainer.setBackground(BG_DARK);
        messagesContainer.setBorder(new EmptyBorder(15, 15, 15, 15));

        scrollPane = new JScrollPane(messagesContainer);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(BG_DARK);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        styleScrollBar(scrollPane.getVerticalScrollBar());
        add(scrollPane, BorderLayout.CENTER);

        // --- 3. ZONE DE SAISIE EN BAS ---
        JPanel bottomPanel = new JPanel(new BorderLayout(8, 0));
        bottomPanel.setBackground(HEADER_BG);
        bottomPanel.setBorder(new EmptyBorder(12, 15, 12, 15));

        JButton btnAttach = createRoundedButton("📎", new Color(51, 65, 85));
        btnAttach.setToolTipText("Envoyer un fichier ou une image");
        btnAttach.addActionListener(e -> handleSendFile());

        txtMessage = new JTextField();
        txtMessage.setBackground(BG_DARK);
        txtMessage.setForeground(TEXT_WHITE);
        txtMessage.setCaretColor(TEXT_WHITE);
        txtMessage.setFont(new Font("SansSerif", Font.PLAIN, 14));
        txtMessage.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(71, 85, 105), 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        txtMessage.addActionListener(e -> handleSendMessage());

        txtMessage.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { onTyping(); }
            @Override
            public void removeUpdate(DocumentEvent e) { onTyping(); }
            @Override
            public void changedUpdate(DocumentEvent e) {}
        });

        btnSend = createRoundedButton("Envoyer ➤", BUBBLE_SENT);
        btnSend.setPreferredSize(new Dimension(110, 38));
        btnSend.addActionListener(e -> handleSendMessage());

        bottomPanel.add(btnAttach, BorderLayout.WEST);
        bottomPanel.add(txtMessage, BorderLayout.CENTER);
        bottomPanel.add(btnSend, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    
     private void handleSendFile() {
         JFileChooser chooser = new JFileChooser();
         if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
             File file = chooser.getSelectedFile();
             // Limite de sécurité à 5 Mo pour RMI
             if (file.length() > 5 * 1024 * 1024) {
                 JOptionPane.showMessageDialog(this, "Fichier trop volumineux (max 5 Mo).", "Erreur", JOptionPane.WARNING_MESSAGE);
                 return;
             }
             try {
                 byte[] data = Files.readAllBytes(file.toPath());
                 Message fileMsg = new Message(myUsername, file.getName(), data);
                 rmiManager.addMessageToHistory(fileMsg);
                 saveToLocalFile(fileMsg);

                 MessageBubbleUI ui = addMessageBubble(fileMsg, true);

                 new Thread(() -> {
                     // try/catch À L'INTÉRIEUR de la boucle : un lien mort ne bloque plus les autres
                     for (rmi.ChatService peer : new java.util.ArrayList<>(rmiManager.getRemoteServices())) {
                         try {
                             peer.receiveMessage(fileMsg);
                         } catch (Exception ignored) {}
                     }
                     SwingUtilities.invokeLater(ui::markAsDelivered);
                 }).start();
             } catch (Exception ex) {
                 JOptionPane.showMessageDialog(this, "Impossible de lire le fichier.", "Erreur", JOptionPane.ERROR_MESSAGE);
               }
         }
     }

     // Sauvegarde automatique de l'historique sur le disque (Bonus : Historique local)
     private void saveToLocalFile(Message msg) {
        try (PrintWriter out = new PrintWriter(new FileWriter("historique_" + myUsername + ".txt", true))) {
            out.println("[" + msg.getTimestamp() + "] " + msg.getSender() + " : " + msg.getContent());
        } catch (Exception ignored) {}

        // Si c'est un fichier (PDF, PNG, etc.), on sauvegarde ses octets dans le dossier local "fichiers_recus"
        if (msg.isFile()) {
            try {
                File dir = new File("fichiers_recus");
                if (!dir.exists()) dir.mkdirs();
                File savedFile = new File(dir, msg.getFileName());
                Files.write(savedFile.toPath(), msg.getFileData());
            } catch (Exception ignored) {}
        }
    }


    // --- GESTION DE LA FRAPPE ---
    private void onTyping() {
        if (!txtMessage.getText().isEmpty()) {
            sendTypingStatus(true);
            typingStopTimer.restart();
        }
    }

    private void sendTypingStatus(boolean isTyping) {
        new Thread(() -> {
            try {
                for (rmi.ChatService peer : rmiManager.getRemoteServices()) {
                    peer.notifyTyping(isTyping);
                }
            } catch (Exception ignored) {}
        }).start();
    }

    @Override
    public void onRemoteTyping(boolean isTyping) {
        SwingUtilities.invokeLater(() -> {
            this.isRemoteTyping = isTyping;
            if (isTyping) {
                if (!typingDotsTimer.isRunning()) typingDotsTimer.start();
            } else {
                typingDotsTimer.stop();
                lblStatus.setText("● En ligne");
                lblStatus.setForeground(new Color(16, 185, 129));
            }
        });
    }

    // --- PHOTO DE PROFIL ---
    private void chooseProfilePicture() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Images (JPG, PNG)", "jpg", "jpeg", "png"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File file = chooser.getSelectedFile();
                BufferedImage original = ImageIO.read(file);
                // Redimensionne proprement en 80x80 pour un transfert RMI instantané
                Image scaled = original.getScaledInstance(80, 80, Image.SCALE_SMOOTH);
                BufferedImage resized = new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = resized.createGraphics();
                g2.drawImage(scaled, 0, 0, null);
                g2.dispose();

                myAvatar.setImage(resized);

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(resized, "png", baos);
                byte[] imageBytes = baos.toByteArray();

                new Thread(() -> {
                    try {
                        for (rmi.ChatService peer : rmiManager.getRemoteServices()) {
                            peer.updateProfilePicture(imageBytes);
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }).start();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Impossible de charger l'image.", "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    @Override
    public void onProfilePictureUpdated(byte[] imageBytes) {
        SwingUtilities.invokeLater(() -> {
            try {
                BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageBytes));
                remoteAvatar.setImage(img);
            } catch (Exception ignored) {}
        });
    }

    // --- ENVOI, MODIFICATION ET SUPPRESSION DE MESSAGES ---
    private void handleSendMessage() {
        String text = txtMessage.getText().trim();
        if (text.isEmpty()) return;

        typingStopTimer.stop();
        sendTypingStatus(false);

        Message msg = new Message(myUsername, text);
        rmiManager.addMessageToHistory(msg);
        saveToLocalFile(msg);
        txtMessage.setText("");

        MessageBubbleUI ui = addMessageBubble(msg, true);

        new Thread(() -> {
            // try/catch À L'INTÉRIEUR de la boucle : un lien mort ne bloque plus les autres
            for (rmi.ChatService peer : new java.util.ArrayList<>(rmiManager.getRemoteServices())) {
                try {
                    peer.receiveMessage(msg);
                } catch (Exception ignored) {}
            }
            // Dès que receiveMessage réussit chez le destinataire -> Double coche bleue !
            SwingUtilities.invokeLater(ui::markAsDelivered);
        }).start();
    }

     @Override
     public void onMessageReceived(Message message) {
         SwingUtilities.invokeLater(() -> {
             Toolkit.getDefaultToolkit().beep(); // Notification sonore !
             rmiManager.addMessageToHistory(message);
             saveToLocalFile(message);

             for (MessageBubbleUI b : messageUIMap.values()) {
                 if (b.isMine) b.markAsRead();
             }
             addMessageBubble(message, false);
         });
     }


    @Override
    public void onRemoteConnected(String remoteUsername, String remoteIp, int remotePort) {
        new Thread(() -> {
            try {
                // On se connecte silencieusement au membre qui revient
                rmiManager.connectSilently(remoteUsername, remoteIp, remotePort);

                // Si nous sommes dans un groupe, on renvoie immédiatement les infos du groupe à tout le monde !
                if (rmiManager.getGroupName() != null) {
                    Thread.sleep(300);
                    for (rmi.ChatService peer : rmiManager.getRemoteServices()) {
                        try {
                            peer.syncGroupInfo(rmiManager.getGroupName(), rmiManager.getGroupMembers(), rmiManager.getGroupAdmins());
                        } catch (Exception ignored) {}
                    }
                    SwingUtilities.invokeLater(() -> updateHeaderForGroup(rmiManager.getGroupName(), rmiManager.getGroupMembers()));
                } else {
                    // Cas discussion privée 1-à-1
                    SwingUtilities.invokeLater(() -> {
                        this.remoteUsername = remoteUsername;
                        lblStatus.setText("● En ligne");
                        lblStatus.setForeground(new Color(16, 185, 129));
                        txtMessage.setEnabled(true);
                        btnSend.setEnabled(true);
                        btnDisconnect.setText("Déconnexion");
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }


    @Override
    public void onMessageEdited(String messageId, String newContent) {
        SwingUtilities.invokeLater(() -> {
            MessageBubbleUI ui = messageUIMap.get(messageId);
            if (ui != null) ui.updateText(newContent, true);
        });
    }

    @Override
    public void onMessageDeleted(String messageId) {
        SwingUtilities.invokeLater(() -> {
            MessageBubbleUI ui = messageUIMap.get(messageId);
            if (ui != null) ui.markAsDeleted();
        });
    }

    @Override
    public void onRemoteDisconnected(String remoteUsername) {
        SwingUtilities.invokeLater(() -> {
            typingDotsTimer.stop();

            // CAS 1 : Discussion de GROUPE -> On ne bloque PAS le chat des autres !
            if (rmiManager.getGroupName() != null) {
                rmiManager.removeMemberByName(remoteUsername);
                updateHeaderForGroup(rmiManager.getGroupName(), rmiManager.getGroupMembers());
                JOptionPane.showMessageDialog(this, remoteUsername + " a quitté le groupe.", "Information", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            // CAS 2 : Discussion PRIVÉE (1-à-1) -> On bloque en attendant la reconnexion
            rmiManager.clearRemoteService();
            lblStatus.setText("● " + remoteUsername + " s'est déconnecté");
            lblStatus.setForeground(Color.ORANGE);
            txtMessage.setEnabled(false);
            btnSend.setEnabled(false);
            btnDisconnect.setText("Retour connexion");
            JOptionPane.showMessageDialog(this, remoteUsername + " a quitté la conversation.", "Information", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void handleDisconnect() {
        new Thread(() -> {
            try {
                for (rmi.ChatService peer : rmiManager.getRemoteServices()) {
                    try {
                        peer.notifyDisconnection(myUsername);
                    } catch (Exception ignored) {}
                }
            } catch (Exception ignored) {
            } finally {
                // On réinitialise uniquement le lien vers l'ancien correspondant
                rmiManager.clearRemoteService();

                SwingUtilities.invokeLater(() -> {
                    ConnectionFrame newConn = new ConnectionFrame(
                        rmiManager, 
                        myUsername, 
                        rmiManager.getLocalIp(), 
                        rmiManager.getLocalPort()
                    );
                    newConn.setVisible(true);
                    this.dispose();
                });
            }
        }).start();
    }


    // --- CONSTRUCTION D'UNE BULLE INTERACTIVE ---
    private MessageBubbleUI addMessageBubble(Message msg, boolean isMine) {
        JPanel row = new JPanel(new FlowLayout(isMine ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        row.setBackground(BG_DARK);

        RoundedPanel bubble = new RoundedPanel(16, isMine ? BUBBLE_SENT : BUBBLE_RECEIVED);
        bubble.setLayout(new BoxLayout(bubble, BoxLayout.Y_AXIS));
        bubble.setBorder(new EmptyBorder(10, 14, 8, 14));

        // En-tête de bulle : Nom + Heure
        JLabel lblMeta = new JLabel();
        lblMeta.setForeground(new Color(203, 213, 225));
        lblMeta.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblMeta.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Ligne du bas : Texte du message à gauche + Double coche ✓✓ à droite
        JPanel contentRow = new JPanel(new BorderLayout(10, 0));
        contentRow.setOpaque(false);
        contentRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        String safeText = msg.getContent().replace("<", "&lt;").replace(">", "&gt;");
        JLabel lblText = new JLabel("<html><p style='width: 220px;'>" + safeText + "</p></html>");
        lblText.setForeground(TEXT_WHITE);
        lblText.setFont(new Font("SansSerif", Font.PLAIN, 14));

        JLabel lblChecks = new JLabel(isMine ? "✓✓" : "");
        lblChecks.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblChecks.setForeground(new Color(148, 163, 184)); // Gris au départ
        lblChecks.setVerticalAlignment(SwingConstants.BOTTOM);

        contentRow.add(lblText, BorderLayout.CENTER);
        if (isMine) {
            contentRow.add(lblChecks, BorderLayout.EAST);
        }

        bubble.add(lblMeta);
        bubble.add(Box.createVerticalStrut(4));
        bubble.add(contentRow);
        row.add(bubble);

        MessageBubbleUI bubbleUI = new MessageBubbleUI(msg, isMine, row, lblMeta, lblText, lblChecks);
        messageUIMap.put(msg.getId(), bubbleUI);

        // Menu clic droit (Modifier / Supprimer) sur NOS messages
        if (isMine) {
            JPopupMenu menu = new JPopupMenu();
            JMenuItem itemEdit = new JMenuItem("Modifier le message");
            JMenuItem itemDelete = new JMenuItem("Supprimer le message");

            itemEdit.addActionListener(e -> {
                if (bubbleUI.isDeleted) return;
                String newText = JOptionPane.showInputDialog(this, "Modifier votre message :", bubbleUI.currentContent);
                if (newText != null && !newText.trim().isEmpty()) {
                    bubbleUI.updateText(newText.trim(), true);
                    new Thread(() -> {
                        try {
                            for (rmi.ChatService peer : rmiManager.getRemoteServices()) {
                                peer.editMessage(msg.getId(), newText.trim());
                            }
                        } catch (Exception ignored) {}
                    }).start();
                }
            });

            itemDelete.addActionListener(e -> {
                if (bubbleUI.isDeleted) return;
                bubbleUI.markAsDeleted();
                new Thread(() -> {
                    try {
                        for (rmi.ChatService peer : rmiManager.getRemoteServices()) {
                            peer.deleteMessage(msg.getId());
                        }
                    } catch (Exception ignored) {}
                }).start();
            });

            menu.add(itemEdit);
            menu.add(itemDelete);
            bubble.setComponentPopupMenu(menu);
            bubble.setToolTipText("Clic droit pour modifier ou supprimer");
        }

        // Si c'est un fichier reçu, un clic permet de le télécharger/enregistrer
        if (msg.isFile() && !isMine) {
            bubble.setCursor(new Cursor(Cursor.HAND_CURSOR));
            bubble.setToolTipText("Cliquez pour enregistrer ce fichier");
            bubble.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    JFileChooser saver = new JFileChooser();
                    saver.setSelectedFile(new File(msg.getFileName()));
                    if (saver.showSaveDialog(ChatFrame.this) == JFileChooser.APPROVE_OPTION) {
                        try {
                            Files.write(saver.getSelectedFile().toPath(), msg.getFileData());
                            JOptionPane.showMessageDialog(ChatFrame.this, "Fichier enregistré avec succès !");
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(ChatFrame.this, "Erreur lors de l'enregistrement.", "Erreur", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                }
           });
        }


        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height + 10));
        messagesContainer.add(row);
        messagesContainer.add(Box.createVerticalStrut(10));

        messagesContainer.revalidate();
        messagesContainer.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });

        return bubbleUI;
    }

    private void handleAddGroupPeer() {
        String currentGroup = rmiManager.getGroupName();

        // 1. Si le groupe n'existe pas encore, celui qui le crée devient le 1er Admin !
        if (currentGroup == null) {
            currentGroup = JOptionPane.showInputDialog(this, "Nom du groupe à créer :", "Groupe Master DevOps");
            if (currentGroup == null || currentGroup.trim().isEmpty()) return;
            rmiManager.setGroupName(currentGroup.trim());
            rmiManager.addAdmin(myUsername); // Le créateur devient Admin !
        } else {
            // 2. Si le groupe existe déjà, vérifier que l'utilisateur est Admin
            if (!rmiManager.isAdmin(myUsername)) {
                JOptionPane.showMessageDialog(this, "Accès refusé : seuls les administrateurs peuvent ajouter des membres.", "Permission requise", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        String ip = JOptionPane.showInputDialog(this, "Adresse IP du participant à ajouter :", rmiManager.getLocalIp());
        if (ip == null || ip.trim().isEmpty()) return;

        String portStr = JOptionPane.showInputDialog(this, "Port RMI du participant :", "1101");
        if (portStr == null || portStr.trim().isEmpty()) return;

        int port;
        try {
            port = Integer.parseInt(portStr.trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Le port doit être un nombre.", "Erreur", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 3. Vérifier si la personne est déjà dans le groupe (ou si c'est soi-même)
        if (rmiManager.isAlreadyMember(ip.trim(), port)) {
            JOptionPane.showMessageDialog(this, "Cet utilisateur est déjà membre du groupe !", "Déjà présent", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        final String finalGroupName = rmiManager.getGroupName();
        new Thread(() -> {
            try {
                String newPeerName = rmiManager.connectToRemote(ip.trim(), port, myUsername, rmiManager.getLocalIp(), rmiManager.getLocalPort());
                Thread.sleep(300); // Laisse le temps à la fenêtre du nouveau membre de s'ouvrir !
                for (rmi.ChatService peer : rmiManager.getRemoteServices()) {
                    peer.syncGroupInfo(finalGroupName, rmiManager.getGroupMembers(), rmiManager.getGroupAdmins());
                }

                SwingUtilities.invokeLater(() -> {
                    updateHeaderForGroup(finalGroupName, rmiManager.getGroupMembers());
                    JOptionPane.showMessageDialog(this, newPeerName + " a rejoint le groupe \"" + finalGroupName + "\" !");
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> 
                    JOptionPane.showMessageDialog(this, "Impossible d'ajouter ce participant : " + ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE)
                );
            }
        }).start();
    }

    // Fenêtre "Membres & Administrateurs" (permet à un Admin de nommer un autre Admin)
    private void handleShowMembersAndAdmins() {
        if (rmiManager.getGroupName() == null) {
            JOptionPane.showMessageDialog(this, "Discussion privée entre " + myUsername + " et " + remoteUsername + ".", "Participants", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        StringBuilder sb = new StringBuilder("Groupe : " + rmiManager.getGroupName() + "\n\n");
        java.util.List<String> nonAdminNames = new java.util.ArrayList<>();

        for (String info : rmiManager.getGroupMembers()) {
            String name = info.split("\\|")[0];
            boolean admin = rmiManager.isAdmin(name);
            sb.append("• ").append(name).append(admin ? "  [👑 Admin]" : "  [Membre]").append("\n");
            if (!admin) nonAdminNames.add(name);
        }

        // Si je suis Admin et qu'il y a des membres non-admins, je peux en promouvoir un !
        if (rmiManager.isAdmin(myUsername) && !nonAdminNames.isEmpty()) {
            sb.append("\nVoulez-vous nommer un membre Administrateur ?");
            int choice = JOptionPane.showConfirmDialog(this, sb.toString(), "Membres du groupe", JOptionPane.YES_NO_OPTION);
            if (choice == JOptionPane.YES_OPTION) {
                String selected = (String) JOptionPane.showInputDialog(
                    this, "Choisissez le membre à promouvoir Admin :", "Nommer Admin",
                    JOptionPane.QUESTION_MESSAGE, null, nonAdminNames.toArray(), nonAdminNames.get(0)
                );
                if (selected != null) {
                    rmiManager.addAdmin(selected);
                    new Thread(() -> {
                        try {
                            for (rmi.ChatService peer : rmiManager.getRemoteServices()) {
                                peer.syncGroupInfo(rmiManager.getGroupName(), rmiManager.getGroupMembers(), rmiManager.getGroupAdmins());
                            }
                        } catch (Exception ignored) {}
                    }).start();
                    JOptionPane.showMessageDialog(this, selected + " est maintenant Administrateur du groupe !");
                }
            }
        } else {
            JOptionPane.showMessageDialog(this, sb.toString(), "Membres du groupe", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    @Override
    public void onGroupInfoUpdated(String groupName, java.util.List<String> allMembersInfo, java.util.List<String> adminsList) {
        rmiManager.setGroupName(groupName);
        rmiManager.setGroupAdmins(adminsList);

        for (String memberInfo : allMembersInfo) {
            String[] parts = memberInfo.split("\\|");
            if (parts.length == 3) {
                rmiManager.addMemberInfo(parts[0], parts[1], Integer.parseInt(parts[2]));
                rmiManager.connectSilently(parts[0], parts[1], Integer.parseInt(parts[2]));
            }
        }
        SwingUtilities.invokeLater(() -> updateHeaderForGroup(groupName, rmiManager.getGroupMembers()));
    }

    private void updateHeaderForGroup(String groupName, java.util.List<String> allMembersInfo) {
        lblPeer.setText(groupName);
        remoteAvatar.setInitial(groupName); // Affiche "G" pour "Groupe Master DevOps" !

        boolean amIAdmin = rmiManager.isAdmin(myUsername);
        btnAddPeer.setVisible(amIAdmin); // Caché si je ne suis pas Admin !

        String roleTag = amIAdmin ? " • Admin" : "";
        lblStatus.setText("● " + allMembersInfo.size() + " membres" + roleTag);
        lblStatus.setForeground(new Color(16, 185, 129));
        setTitle("Java RMI Chat — " + groupName + " (" + myUsername + ")");
    }

 private void handleViewLocalHistory() {
        File historyFile = new File("historique_" + myUsername + ".txt");
        if (!historyFile.exists()) {
            JOptionPane.showMessageDialog(this, "Aucun historique enregistré pour le moment.", "Historique", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            String content = Files.readString(historyFile.toPath());
            JPanel panel = new JPanel(new BorderLayout(0, 10));

            JTextArea area = new JTextArea(content, 16, 44);
            area.setEditable(false);
            area.setBackground(BG_DARK);
            area.setForeground(TEXT_WHITE);
            area.setFont(new Font("Monospaced", Font.PLAIN, 12));
            panel.add(new JScrollPane(area), BorderLayout.CENTER);

            // Vérifie s'il y a des fichiers sauvegardés dans "fichiers_recus/"
            File dir = new File("fichiers_recus");
            File[] files = dir.exists() ? dir.listFiles() : null;

            if (files != null && files.length > 0) {
                JPanel fileBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
                JComboBox<String> comboFiles = new JComboBox<>();
                for (File f : files) {
                    comboFiles.addItem(f.getName());
                }

                JButton btnDownload = new JButton("💾 Enregistrer ce fichier");
                btnDownload.addActionListener(e -> {
                    String selectedName = (String) comboFiles.getSelectedItem();
                    if (selectedName == null) return;
                    File sourceFile = new File(dir, selectedName);
                    JFileChooser saver = new JFileChooser();
                    saver.setSelectedFile(new File(selectedName));
                    if (saver.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                        try {
                            Files.copy(sourceFile.toPath(), saver.getSelectedFile().toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                            JOptionPane.showMessageDialog(this, "Fichier enregistré avec succès !");
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(this, "Erreur lors de l'enregistrement.", "Erreur", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                });

                fileBar.add(new JLabel("Fichiers de l'historique :"));
                fileBar.add(comboFiles);
                fileBar.add(btnDownload);
                panel.add(fileBar, BorderLayout.SOUTH);
            }

            JOptionPane.showMessageDialog(this, panel, "Historique local (" + historyFile.getName() + ")", JOptionPane.PLAIN_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur de lecture de l'historique.", "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Classe utilitaire pour manipuler facilement une bulle existante
    private class MessageBubbleUI {
        Message msg;
        boolean isMine;
        boolean isEdited = false;
        boolean isDeleted = false;
        String currentContent;
        JPanel row;
        JLabel lblMeta;
        JLabel lblText;
        JLabel lblChecks;

        MessageBubbleUI(Message msg, boolean isMine, JPanel row, JLabel lblMeta, JLabel lblText, JLabel lblChecks) {
            this.msg = msg;
            this.isMine = isMine;
            this.currentContent = msg.getContent();
            this.row = row;
            this.lblMeta = lblMeta;
            this.lblText = lblText;
            this.lblChecks = lblChecks;
            refreshMeta();
        }

        void markAsDelivered() {
            // Reste gris tant que le destinataire n'a pas répondu
            lblChecks.setForeground(new Color(203, 213, 225));
        }

        void markAsRead() {
            // Passe en VERT vif quand le destinataire répond !
            lblChecks.setForeground(new Color(74, 222, 128));
        }

        void updateText(String newText, boolean edited) {
            if (isDeleted) return;
            this.currentContent = newText;
            this.isEdited = edited;
            String safeText = newText.replace("<", "&lt;").replace(">", "&gt;");
            lblText.setText("<html><p style='width: 220px;'>" + safeText + "</p></html>");
            refreshMeta();
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height + 10));
            messagesContainer.revalidate();
        }

        void markAsDeleted() {
            this.isDeleted = true;
            lblText.setText("<html><i>🚫 Ce message a été supprimé</i></html>");
            refreshMeta();
        }

        void refreshMeta() {
            String author = isMine ? "Moi" : msg.getSender();
            String editedTag = (isEdited && !isDeleted) ? " (modifié)" : "";
            lblMeta.setText(author + " • " + msg.getTimestamp() + editedTag);
        }
    }


    // =========================================================================
    // COMPOSANTS GRAPHIQUES PERSONNALISÉS
    // =========================================================================

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color backgroundColor;

        public RoundedPanel(int radius, Color bgColor) {
            this.radius = radius;
            this.backgroundColor = bgColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(backgroundColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.dispose();
        }
    }

    private static class AvatarPanel extends JPanel {
        private String initial; // <-- retiré "final" pour pouvoir la modifier
        private final Color circleColor;
        private BufferedImage profileImage;

        public AvatarPanel(String name, Color circleColor) {
            this.initial = (name != null && !name.isEmpty()) ? name.substring(0, 1).toUpperCase() : "?";
            this.circleColor = circleColor;
            setPreferredSize(new Dimension(40, 40));
            setOpaque(false);
        }

        public void setImage(BufferedImage img) {
            this.profileImage = img;
            repaint();
        }

        public void setInitial(String name) {
            this.initial = (name != null && !name.isEmpty()) ? name.substring(0, 1).toUpperCase() : "?";
            this.profileImage = null;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (profileImage != null) {
                // Découpe circulaire de la photo de profil
                g2.setClip(new Ellipse2D.Float(0, 0, getWidth(), getHeight()));
                g2.drawImage(profileImage, 0, 0, getWidth(), getHeight(), null);
            } else {
                g2.setColor(circleColor);
                g2.fillOval(0, 0, getWidth(), getHeight());

                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 16));
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(initial)) / 2;
                int y = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(initial, x, y);
            }
            g2.dispose();
        }
    }

    private JButton createRoundedButton(String text, Color bgColor) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void styleScrollBar(JScrollBar scrollBar) {
        scrollBar.setPreferredSize(new Dimension(8, 0));
        scrollBar.setBackground(BG_DARK);
        scrollBar.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = SCROLLBAR_THUMB;
                this.trackColor = BG_DARK;
            }

            @Override
            protected JButton createDecreaseButton(int orientation) { return createZeroButton(); }

            @Override
            protected JButton createIncreaseButton(int orientation) { return createZeroButton(); }

            private JButton createZeroButton() {
                JButton btn = new JButton();
                btn.setPreferredSize(new Dimension(0, 0));
                return btn;
            }

            @Override
            protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(thumbColor);
                g2.fillRoundRect(thumbBounds.x, thumbBounds.y, thumbBounds.width, thumbBounds.height, 8, 8);
                g2.dispose();
            }
        });
    }
}