package rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;
import model.Message;

public interface ChatService extends Remote {
    void receiveMessage(Message message) throws RemoteException;
    String notifyConnection(String remoteUsername, String remoteIp, int remotePort) throws RemoteException;
    void notifyDisconnection(String remoteUsername) throws RemoteException;

    // Nouvelles méthodes façon WhatsApp
    void notifyTyping(boolean isTyping) throws RemoteException;
    void editMessage(String messageId, String newContent) throws RemoteException;
    void deleteMessage(String messageId) throws RemoteException;
    void updateProfilePicture(byte[] imageBytes) throws RemoteException;
}
