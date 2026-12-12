package rmi;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.List;
import model.Message;

public class RMIManager {
    
    public static final String SERVICE_NAME = "ChatService";

    private Registry localRegistry;
    private ChatServiceImpl localService;
    private List<ChatService> remoteServices = new ArrayList<>();

    private String localIp;
    private int localPort;
    private String lastRemoteIp = "127.0.0.1";
    private int lastRemotePort = 1100;

    // Historique des messages conservé en mémoire lors d'une reconnexion
    private List<Message> messageHistory = new ArrayList<>();

    private String myUsername;
    private String groupName = null;
    private List<String> groupMembers = new ArrayList<>(); // Format "Nom|IP|Port"
    private List<String> groupAdmins = new ArrayList<>();  // Liste des pseudos Admins

    public void startLocalService(String localUsername, String localIp, int localPort, ChatServiceImpl.ChatListener listener) throws Exception {
        this.myUsername = localUsername;
        this.localIp = localIp;
        this.localPort = localPort;
        this.groupMembers.clear();
        this.groupMembers.add(localUsername + "|" + localIp + "|" + localPort);

        System.setProperty("java.rmi.server.hostname", localIp);
        localService = new ChatServiceImpl(localUsername, localPort, listener);
        localRegistry = LocateRegistry.createRegistry(localPort);
        localRegistry.rebind(SERVICE_NAME, localService);
    }

    // Retourne le nom d'utilisateur du correspondant et sauvegarde ses coordonnées
    public String connectToRemote(String remoteIp, int remotePort, String myName, String myIp, int myPort) throws Exception {
        this.lastRemoteIp = remoteIp;
        this.lastRemotePort = remotePort;

        Registry remoteRegistry = LocateRegistry.getRegistry(remoteIp, remotePort);
        ChatService service = (ChatService) remoteRegistry.lookup(SERVICE_NAME);
        String remoteName = service.notifyConnection(myName, myIp, myPort);

        if (!remoteServices.contains(service)) {
            remoteServices.add(service);
        }
        addMemberInfo(remoteName, remoteIp, remotePort);
        return remoteName;
    }

    // Connexion silencieuse entre membres d'un même groupe (évite la boucle infinie)
    public void connectSilently(String remoteName, String remoteIp, int remotePort) {
        try {
            // Ne pas se connecter à soi-même
            if (remoteName.equalsIgnoreCase(myUsername) && remotePort == localPort) return;

            Registry remoteRegistry = LocateRegistry.getRegistry(remoteIp, remotePort);
            ChatService service = (ChatService) remoteRegistry.lookup(SERVICE_NAME);

            // Vérifier si ce service n'est pas déjà dans la liste
            if (!remoteServices.contains(service)) {
                remoteServices.add(service);
            }
            addMemberInfo(remoteName, remoteIp, remotePort);
        } catch (Exception e) {
            // Si remoteIp échoue (ex: 192.168.56.1 en local), on tente 127.0.0.1
            try {
                if (!remoteIp.equals("127.0.0.1")) {
                    Registry remoteRegistry = LocateRegistry.getRegistry("127.0.0.1", remotePort);
                    ChatService service = (ChatService) remoteRegistry.lookup(SERVICE_NAME);
                    if (!remoteServices.contains(service)) {
                        remoteServices.add(service);
                    }
                    addMemberInfo(remoteName, "127.0.0.1", remotePort);
                }
            } catch (Exception ignored) {}
        }
    }

    public void addMemberInfo(String name, String ip, int port) {
        // Supprime toute entrée qui a déjà le même nom OU le même couple IP:Port
        groupMembers.removeIf(m -> {
            String[] parts = m.split("\\|");
            if (parts.length == 3) {
                boolean sameName = parts[0].equalsIgnoreCase(name);
                boolean samePort = Integer.parseInt(parts[2]) == port && (parts[1].equals(ip) || parts[1].equals("127.0.0.1") || ip.equals("127.0.0.1"));
                return sameName || samePort;
            }
            return false;
        });
        groupMembers.add(name + "|" + ip + "|" + port);
    }

    // Remplace entièrement la liste des membres (appelé depuis onGroupInfoUpdated)
    // avec déduplication sur IP:Port pour éviter tout doublon
    public void setGroupMembers(List<String> members) {
        this.groupMembers.clear();
        if (members == null) return;
        for (String member : members) {
            String[] parts = member.split("\\|");
            if (parts.length == 3) {
                try {
                    int port = Integer.parseInt(parts[2]);
                    // addMemberInfo déduplique déjà sur IP:Port
                    addMemberInfo(parts[0], parts[1], port);
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    public boolean isAlreadyMember(String ip, int port) {
        String targetIp = ip.equals("127.0.0.1") ? localIp : ip;
        for (String info : groupMembers) {
            String[] parts = info.split("\\|");
            if (parts.length == 3) {
                String mIp = parts[1].equals("127.0.0.1") ? localIp : parts[1];
                int mPort = Integer.parseInt(parts[2]);
                if ((mIp.equals(targetIp) || parts[1].equals(ip)) && mPort == port) {
                    return true;
                }
            }
        }
        return false;
    }

    public void addAdmin(String username) {
        if (!groupAdmins.contains(username)) {
            groupAdmins.add(username);
        }
    }

    public boolean isAdmin(String username) {
        return groupAdmins.contains(username);
    }

    public List<String> getGroupAdmins() { return groupAdmins; }
    public void setGroupAdmins(List<String> admins) {
        this.groupAdmins.clear();
        this.groupAdmins.addAll(admins);
    }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
    public List<String> getGroupMembers() { return groupMembers; }

    // Réinitialise uniquement le lien distant lors d'une déconnexion pour permettre la reconnexion
    public void clearRemoteService() {
        this.remoteServices.clear();
    }

    // Garde clearRemoteService() pour la déconnexion personnelle, mais ajoute :
    public void removeMemberByName(String name) {
        groupMembers.removeIf(m -> m.split("\\|")[0].equalsIgnoreCase(name));
    }

    public void addMessageToHistory(Message msg) {
        messageHistory.add(msg);
    }

    public List<Message> getMessageHistory() {
        return messageHistory;
    }

    public List<ChatService> getRemoteServices() {
        return remoteServices;
    }

    public ChatServiceImpl getLocalService() {
        return localService;
    }

    public String getLocalIp() {
        return localIp;
    }

    public int getLocalPort() {
        return localPort;
    }

    public String getLastRemoteIp() {
        return lastRemoteIp;
    }

    public int getLastRemotePort() {
        return lastRemotePort;
    }
}