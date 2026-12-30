package dev.portfolio.api;

import dev.portfolio.model.Project;
import dev.portfolio.model.ProfilePhoto;
import dev.portfolio.model.ResumeDocument;
import dev.portfolio.model.SiteSettings;
import dev.portfolio.model.Skill;
import dev.portfolio.repository.ProjectRepository;
import dev.portfolio.repository.ProfilePhotoRepository;
import dev.portfolio.repository.ResumeRepository;
import dev.portfolio.repository.SiteSettingsRepository;
import dev.portfolio.repository.SkillRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Locale;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private static final long MAX_RESUME_SIZE = 10 * 1024 * 1024;
    private static final long MAX_PROFILE_PHOTO_SIZE = 5 * 1024 * 1024;
    private static final long RESUME_ID = 1L;
    private static final long PROFILE_PHOTO_ID = 1L;

    private final SiteSettingsRepository settingsRepository;
    private final ProjectRepository projectRepository;
    private final SkillRepository skillRepository;
    private final ResumeRepository resumeRepository;
    private final ProfilePhotoRepository profilePhotoRepository;

    public AdminController(SiteSettingsRepository settingsRepository,
                           ProjectRepository projectRepository,
                           SkillRepository skillRepository,
                           ResumeRepository resumeRepository,
                           ProfilePhotoRepository profilePhotoRepository) {
        this.settingsRepository = settingsRepository;
        this.projectRepository = projectRepository;
        this.skillRepository = skillRepository;
        this.resumeRepository = resumeRepository;
        this.profilePhotoRepository = profilePhotoRepository;
    }

    @GetMapping("/session")
    public AdminSession getSession(Authentication authentication) {
        return new AdminSession(authentication.getName(), "ADMIN");
    }

    @PutMapping(value = "/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PortfolioController.ResumeSummary updateResume(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a PDF file to upload");
        }
        if (file.getSize() > MAX_RESUME_SIZE) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Resume PDF must be 10 MB or smaller");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException cause) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read uploaded resume", cause);
        }
        if (content.length < 5
                || content[0] != '%' || content[1] != 'P' || content[2] != 'D'
                || content[3] != 'F' || content[4] != '-') {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file is not a valid PDF");
        }

        String fileName = safePdfFileName(file.getOriginalFilename());
        resumeRepository.save(new ResumeDocument(RESUME_ID, fileName, content));
        return new PortfolioController.ResumeSummary(true, fileName);
    }

    @PutMapping(value = "/profile-photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PortfolioController.ProfilePhotoSummary updateProfilePhoto(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a JPG or PNG image to upload");
        }
        if (file.getSize() > MAX_PROFILE_PHOTO_SIZE) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Profile photo must be 5 MB or smaller");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException cause) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read uploaded profile photo", cause);
        }

        String contentType = imageContentType(content);
        if (contentType == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload a valid JPG or PNG image");
        }
        profilePhotoRepository.save(new ProfilePhoto(PROFILE_PHOTO_ID, contentType, content));
        return new PortfolioController.ProfilePhotoSummary(true);
    }

    @PutMapping("/settings")
    public SiteSettings updateSettings(@Valid @RequestBody SettingsRequest request) {
        SiteSettings settings = settingsRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Portfolio settings were not found"));
        settings.setHeroEyebrow(request.heroEyebrow());
        settings.setHeroTitle(request.heroTitle());
        settings.setHeroAccent(request.heroAccent());
        settings.setHeroSubtitle(request.heroSubtitle());
        settings.setAboutTitle(request.aboutTitle());
        settings.setAboutText(request.aboutText());
        settings.setContactTitle(request.contactTitle());
        settings.setContactText(request.contactText());
        settings.setEmail(request.email());
        settings.setLocation(request.location());
        settings.setLinkedinUrl(request.linkedinUrl());
        settings.setGithubUrl(request.githubUrl());
        settings.setInstagramUrl(request.instagramUrl());
        return settingsRepository.save(settings);
    }

    @PostMapping("/projects")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public Project addProject(@Valid @RequestBody ProjectRequest request) {
        Project project = new Project(request.title(), request.description(), request.technologies(), request.link());
        project.setRepositoryUrl(request.repositoryUrl());
        return projectRepository.save(project);
    }

    @PutMapping("/projects/{id}")
    public Project updateProject(@PathVariable Long id, @Valid @RequestBody ProjectRequest request) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        project.setTitle(request.title());
        project.setDescription(request.description());
        project.setTechnologies(request.technologies());
        project.setLink(request.link());
        project.setRepositoryUrl(request.repositoryUrl());
        return projectRepository.save(project);
    }

    @DeleteMapping("/projects/{id}")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProject(@PathVariable Long id) {
        if (!projectRepository.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found");
        projectRepository.deleteById(id);
    }

    @PostMapping("/skills")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public Skill addSkill(@Valid @RequestBody SkillRequest request) {
        return skillRepository.save(new Skill(request.name(), request.category(), request.level()));
    }

    @DeleteMapping("/skills/{id}")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSkill(@PathVariable Long id) {
        if (!skillRepository.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Skill not found");
        skillRepository.deleteById(id);
    }

    public record AdminSession(String username, String role) {}

    public record SettingsRequest(
            @NotBlank @Size(max = 100) String heroEyebrow,
            @NotBlank @Size(max = 120) String heroTitle,
            @NotBlank @Size(max = 80) String heroAccent,
            @NotBlank @Size(max = 600) String heroSubtitle,
            @NotBlank @Size(max = 140) String aboutTitle,
            @NotBlank @Size(max = 1200) String aboutText,
            @NotBlank @Size(max = 140) String contactTitle,
            @NotBlank @Size(max = 600) String contactText,
            @NotBlank @Email @Size(max = 180) String email,
            @NotBlank @Size(max = 100) String location,
            @Size(max = 500) @Pattern(regexp = "^(https?://\\S+)?$") String linkedinUrl,
            @Size(max = 500) @Pattern(regexp = "^(https?://\\S+)?$") String githubUrl,
            @Size(max = 500) @Pattern(regexp = "^(https?://\\S+)?$") String instagramUrl) {}

    public record ProjectRequest(
            @NotBlank @Size(max = 120) String title,
            @NotBlank @Size(max = 1000) String description,
            @Size(max = 300) String technologies,
            @Size(max = 500) String link,
            @Size(max = 500) @Pattern(regexp = "^(https?://\\S+)?$") String repositoryUrl) {}

    public record SkillRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 60) String category,
            @Min(0) @Max(100) int level) {}

    private String safePdfFileName(String originalFilename) {
        String name = originalFilename == null ? "resume.pdf" : originalFilename.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1)
                .replaceAll("[^A-Za-z0-9._ -]", "_")
                .trim();
        if (name.isBlank()) name = "resume.pdf";
        if (name.length() > 176) name = name.substring(0, 176);
        if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) name += ".pdf";
        return name;
    }

    private String imageContentType(byte[] content) {
        if (content.length >= 8
                && (content[0] & 0xff) == 0x89 && content[1] == 'P' && content[2] == 'N'
                && content[3] == 'G' && (content[4] & 0xff) == 0x0d
                && (content[5] & 0xff) == 0x0a && (content[6] & 0xff) == 0x1a
                && (content[7] & 0xff) == 0x0a) {
            return "image/png";
        }
        if (content.length >= 3
                && (content[0] & 0xff) == 0xff && (content[1] & 0xff) == 0xd8
                && (content[2] & 0xff) == 0xff) {
            return "image/jpeg";
        }
        return null;
    }
}
