package dev.portfolio.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Entity
public class Project {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank @Size(max = 120)
    private String title;
    @NotBlank @Size(max = 1000)
    private String description;
    @Size(max = 300)
    private String technologies;
    @Size(max = 500)
    private String link;
    @Size(max = 500)
    @Pattern(regexp = "^(https?://\\S+)?$")
    private String repositoryUrl;

    protected Project() {}

    public Project(String title, String description, String technologies, String link) {
        this.title = title;
        this.description = description;
        this.technologies = technologies;
        this.link = link;
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getTechnologies() { return technologies; }
    public void setTechnologies(String technologies) { this.technologies = technologies; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
    public String getRepositoryUrl() { return repositoryUrl; }
    public void setRepositoryUrl(String repositoryUrl) { this.repositoryUrl = repositoryUrl; }
}
