package rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import model.Message;

public interface ChatService extends Remote {
    void receiveMessage(Message message) throws RemoteException;
    String notifyConnection(String remoteUsername, String remoteIp, int remotePort) throws RemoteException;
    void notifyDisconnection(String remoteUsername) throws RemoteException;

    void notifyTyping(boolean isTyping) throws RemoteException;
    void editMessage(String messageId, String newContent) throws RemoteException;
    void deleteMessage(String messageId) throws RemoteException;
    void updateProfilePicture(byte[] imageBytes) throws RemoteException;

    // Synchronisation du groupe + liste des membres + liste des admins
    void syncGroupInfo(String groupName, List<String> allMembersInfo, List<String> adminsList) throws RemoteException;
}
