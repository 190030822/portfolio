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
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/portfolio")
public class PortfolioController {
    private final SiteSettingsRepository settingsRepository;
    private final ProjectRepository projectRepository;
    private final SkillRepository skillRepository;
    private final ResumeRepository resumeRepository;
    private final ProfilePhotoRepository profilePhotoRepository;

    public PortfolioController(SiteSettingsRepository settingsRepository,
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

    @GetMapping
    public PortfolioResponse getPortfolio() {
        SiteSettings settings = settingsRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Portfolio has not been initialized"));
        var resume = resumeRepository.findById(1L);
        ResumeSummary summary = resume
                .map(document -> new ResumeSummary(true, document.getFileName()))
                .orElseGet(() -> new ResumeSummary(false, null));
        ProfilePhotoSummary photoSummary = new ProfilePhotoSummary(profilePhotoRepository.existsById(1L));
        return new PortfolioResponse(settings, projectRepository.findAll(), skillRepository.findAll(), summary, photoSummary);
    }

    @GetMapping(value = "/resume", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadResume() {
        ResumeDocument resume = resumeRepository.findById(1L)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume has not been uploaded"));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(resume.getFileName()).build().toString())
                .cacheControl(CacheControl.noCache())
                .body(resume.getContent());
    }

    @GetMapping(value = "/profile-photo")
    public ResponseEntity<byte[]> getProfilePhoto() {
        ProfilePhoto photo = profilePhotoRepository.findById(1L)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile photo has not been uploaded"));
        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.noStore())
                .body(photo.getContent());
    }

    public record PortfolioResponse(SiteSettings settings, List<Project> projects, List<Skill> skills,
                                    ResumeSummary resume, ProfilePhotoSummary profilePhoto) {}
    public record ResumeSummary(boolean available, String fileName) {}
    public record ProfilePhotoSummary(boolean available) {}
}
