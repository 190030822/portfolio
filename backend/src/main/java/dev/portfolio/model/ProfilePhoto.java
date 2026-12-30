package dev.portfolio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

@Entity
public class ProfilePhoto {
    @Id
    private Long id;

    @Column(nullable = false, length = 32)
    private String contentType;

    @Lob
    @Column(nullable = false)
    private byte[] content;

    protected ProfilePhoto() {}

    public ProfilePhoto(Long id, String contentType, byte[] content) {
        this.id = id;
        this.contentType = contentType;
        this.content = content;
    }

    public Long getId() { return id; }
    public String getContentType() { return contentType; }
    public byte[] getContent() { return content; }
}
