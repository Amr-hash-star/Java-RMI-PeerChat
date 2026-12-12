package model;

import java.io.Serializable;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String sender;
    private String content;
    private String timestamp;

    // Champs pour les fichiers joints (null si message texte simple)
    private String fileName;
    private byte[] fileData;

    public Message(String sender, String content) {
        this.id = UUID.randomUUID().toString();
        this.sender = sender;
        this.content = content;
        this.timestamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public Message(String sender, String fileName, byte[] fileData) {
        this(sender, "📎 Fichier : " + fileName);
        this.fileName = fileName;
        this.fileData = fileData;
    }

    public String getId() { return id; }
    public String getSender() { return sender; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getTimestamp() { return timestamp; }

    public boolean isFile() { return fileName != null && fileData != null; }
    public String getFileName() { return fileName; }
    public byte[] getFileData() { return fileData; }
}
