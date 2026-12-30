package dev.portfolio.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "site_settings")
public class SiteSettings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank @Size(max = 100)
    private String heroEyebrow;
    @NotBlank @Size(max = 120)
    private String heroTitle;
    @NotBlank @Size(max = 80)
    private String heroAccent;
    @NotBlank @Size(max = 600)
    private String heroSubtitle;
    @NotBlank @Size(max = 140)
    private String aboutTitle;
    @NotBlank @Size(max = 1200)
    private String aboutText;
    @NotBlank @Size(max = 140)
    private String contactTitle;
    @NotBlank @Size(max = 600)
    private String contactText;
    @NotBlank @Email @Size(max = 180)
    private String email;
    @NotBlank @Size(max = 100)
    private String location;
    @Size(max = 500)
    private String linkedinUrl;
    @Size(max = 500)
    private String githubUrl;
    @Size(max = 500)
    private String instagramUrl;

    public SiteSettings() {}

    public Long getId() { return id; }
    public String getHeroEyebrow() { return heroEyebrow; }
    public void setHeroEyebrow(String heroEyebrow) { this.heroEyebrow = heroEyebrow; }
    public String getHeroTitle() { return heroTitle; }
    public void setHeroTitle(String heroTitle) { this.heroTitle = heroTitle; }
    public String getHeroAccent() { return heroAccent; }
    public void setHeroAccent(String heroAccent) { this.heroAccent = heroAccent; }
    public String getHeroSubtitle() { return heroSubtitle; }
    public void setHeroSubtitle(String heroSubtitle) { this.heroSubtitle = heroSubtitle; }
    public String getAboutTitle() { return aboutTitle; }
    public void setAboutTitle(String aboutTitle) { this.aboutTitle = aboutTitle; }
    public String getAboutText() { return aboutText; }
    public void setAboutText(String aboutText) { this.aboutText = aboutText; }
    public String getContactTitle() { return contactTitle; }
    public void setContactTitle(String contactTitle) { this.contactTitle = contactTitle; }
    public String getContactText() { return contactText; }
    public void setContactText(String contactText) { this.contactText = contactText; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }
    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
    public String getInstagramUrl() { return instagramUrl; }
    public void setInstagramUrl(String instagramUrl) { this.instagramUrl = instagramUrl; }
}
