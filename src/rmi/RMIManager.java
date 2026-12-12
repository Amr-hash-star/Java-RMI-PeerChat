package rmi;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class RMIManager {
    
    public static final String SERVICE_NAME = "ChatService";

    private Registry localRegistry;
    private ChatServiceImpl localService;
    private ChatService remoteService;

    public void startLocalService(String localUsername, String localIp, int localPort, ChatServiceImpl.ChatListener listener) throws Exception {
        System.setProperty("java.rmi.server.hostname", localIp);
        localService = new ChatServiceImpl(localUsername, localPort, listener);
        localRegistry = LocateRegistry.createRegistry(localPort);
        localRegistry.rebind(SERVICE_NAME, localService);
    }

    // Retourne le nom d'utilisateur du correspondant
    public String connectToRemote(String remoteIp, int remotePort, String myName, String myIp, int myPort) throws Exception {
        Registry remoteRegistry = LocateRegistry.getRegistry(remoteIp, remotePort);
        remoteService = (ChatService) remoteRegistry.lookup(SERVICE_NAME);
        return remoteService.notifyConnection(myName, myIp, myPort);
    }

    public ChatService getRemoteService() {
        return remoteService;
    }

    public ChatServiceImpl getLocalService() {
        return localService;
    }
}
