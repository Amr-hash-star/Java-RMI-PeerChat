package rmi;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import model.Message;

public class ChatServiceImpl extends UnicastRemoteObject implements ChatService {

    public interface ChatListener {
        void onMessageReceived(Message message);
        void onRemoteConnected(String remoteUsername, String remoteIp, int remotePort);
        void onRemoteDisconnected(String remoteUsername);
        
        // Nouveaux événements UI (avec implémentation vide par défaut pour ConnectionFrame)
        default void onRemoteTyping(boolean isTyping) {}
        default void onMessageEdited(String messageId, String newContent) {}
        default void onMessageDeleted(String messageId) {}
        default void onProfilePictureUpdated(byte[] imageBytes) {}

        // Dans ChatListener :
        default void onGroupInfoUpdated(String groupName, java.util.List<String> allMembersInfo, java.util.List<String> adminsList) {}
    }

    private String localUsername;
    private ChatListener listener;

    public ChatServiceImpl(String localUsername, int exportPort, ChatListener listener) throws RemoteException {
        super(exportPort);
        this.localUsername = localUsername;
        this.listener = listener;
    }

    public void setListener(ChatListener listener) {
        this.listener = listener;
    }

    @Override
    public void receiveMessage(Message message) throws RemoteException {
        if (listener != null) listener.onMessageReceived(message);
    }

    @Override
    public String notifyConnection(String remoteUsername, String remoteIp, int remotePort) throws RemoteException {
        if (listener != null) listener.onRemoteConnected(remoteUsername, remoteIp, remotePort);
        return this.localUsername;
    }

    @Override
    public void notifyDisconnection(String remoteUsername) throws RemoteException {
        if (listener != null) listener.onRemoteDisconnected(remoteUsername);
    }

    @Override
    public void notifyTyping(boolean isTyping) throws RemoteException {
        if (listener != null) listener.onRemoteTyping(isTyping);
    }

    @Override
    public void editMessage(String messageId, String newContent) throws RemoteException {
        if (listener != null) listener.onMessageEdited(messageId, newContent);
    }

    @Override
    public void deleteMessage(String messageId) throws RemoteException {
        if (listener != null) listener.onMessageDeleted(messageId);
    }

    @Override
    public void updateProfilePicture(byte[] imageBytes) throws RemoteException {
        if (listener != null) listener.onProfilePictureUpdated(imageBytes);
    }

    // Dans ChatServiceImpl :
    @Override
    public void syncGroupInfo(String groupName, java.util.List<String> allMembersInfo, java.util.List<String> adminsList) throws RemoteException {
        if (listener != null) listener.onGroupInfoUpdated(groupName, allMembersInfo, adminsList);
    }
}