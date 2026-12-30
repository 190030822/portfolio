package dev.portfolio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

@Entity
public class ResumeDocument {
    @Id
    private Long id;

    @Column(nullable = false, length = 180)
    private String fileName;

    @Lob
    @Column(nullable = false)
    private byte[] content;

    protected ResumeDocument() {}

    public ResumeDocument(Long id, String fileName, byte[] content) {
        this.id = id;
        this.fileName = fileName;
        this.content = content;
    }

    public Long getId() { return id; }
    public String getFileName() { return fileName; }
    public byte[] getContent() { return content; }
}
