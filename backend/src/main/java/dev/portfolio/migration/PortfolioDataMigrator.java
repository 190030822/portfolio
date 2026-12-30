package dev.portfolio.migration;

import dev.portfolio.model.ProfilePhoto;
import dev.portfolio.model.Project;
import dev.portfolio.model.ResumeDocument;
import dev.portfolio.model.SiteSettings;
import dev.portfolio.model.Skill;
import dev.portfolio.repository.ProfilePhotoRepository;
import dev.portfolio.repository.ProjectRepository;
import dev.portfolio.repository.ResumeRepository;
import dev.portfolio.repository.SiteSettingsRepository;
import dev.portfolio.repository.SkillRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Service
public class PortfolioDataMigrator {
    private final SiteSettingsRepository settingsRepository;
    private final ProjectRepository projectRepository;
    private final SkillRepository skillRepository;
    private final ResumeRepository resumeRepository;
    private final ProfilePhotoRepository profilePhotoRepository;
    private final String sourceUrl;
    private final String sourceUsername;
    private final String sourcePassword;

    public PortfolioDataMigrator(
            SiteSettingsRepository settingsRepository,
            ProjectRepository projectRepository,
            SkillRepository skillRepository,
            ResumeRepository resumeRepository,
            ProfilePhotoRepository profilePhotoRepository,
            @Value("${portfolio.migration.source-url}") String sourceUrl,
            @Value("${portfolio.migration.source-username}") String sourceUsername,
            @Value("${portfolio.migration.source-password}") String sourcePassword) {
        this.settingsRepository = settingsRepository;
        this.projectRepository = projectRepository;
        this.skillRepository = skillRepository;
        this.resumeRepository = resumeRepository;
        this.profilePhotoRepository = profilePhotoRepository;
        this.sourceUrl = sourceUrl;
        this.sourceUsername = sourceUsername;
        this.sourcePassword = sourcePassword;
    }

    @Transactional
    public MigrationResult migrate() {
        if (hasTargetData()) {
            throw new IllegalStateException("Neon already contains portfolio data; migration stopped without changing it.");
        }

        try (Connection source = DriverManager.getConnection(sourceUrl, sourceUsername, sourcePassword)) {
            List<SiteSettings> settings = readSettings(source);
            if (settings.isEmpty()) {
                throw new IllegalStateException("The H2 source has no site settings; migration stopped.");
            }

            List<Project> projects = readProjects(source);
            List<Skill> skills = readSkills(source);
            ResumeDocument resume = readResume(source);
            ProfilePhoto photo = readProfilePhoto(source);

            settingsRepository.saveAll(settings);
            projectRepository.saveAll(projects);
            skillRepository.saveAll(skills);
            if (resume != null) {
                resumeRepository.save(resume);
            }
            if (photo != null) {
                profilePhotoRepository.save(photo);
            }

            return new MigrationResult(settings.size(), projects.size(), skills.size(), resume != null, photo != null);
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not read the H2 source database; no Neon data was committed.", exception);
        }
    }

    private boolean hasTargetData() {
        return settingsRepository.count() > 0
                || projectRepository.count() > 0
                || skillRepository.count() > 0
                || resumeRepository.count() > 0
                || profilePhotoRepository.count() > 0;
    }

    private List<SiteSettings> readSettings(Connection source) throws SQLException {
        List<SiteSettings> settings = new ArrayList<>();
        try (Statement statement = source.createStatement();
             ResultSet rows = statement.executeQuery("SELECT * FROM site_settings ORDER BY id")) {
            while (rows.next()) {
                SiteSettings item = new SiteSettings();
                item.setHeroEyebrow(rows.getString("hero_eyebrow"));
                item.setHeroTitle(rows.getString("hero_title"));
                item.setHeroAccent(rows.getString("hero_accent"));
                item.setHeroSubtitle(rows.getString("hero_subtitle"));
                item.setAboutTitle(rows.getString("about_title"));
                item.setAboutText(rows.getString("about_text"));
                item.setContactTitle(rows.getString("contact_title"));
                item.setContactText(rows.getString("contact_text"));
                item.setEmail(rows.getString("email"));
                item.setLocation(rows.getString("location"));
                item.setLinkedinUrl(rows.getString("linkedin_url"));
                item.setGithubUrl(rows.getString("github_url"));
                item.setInstagramUrl(rows.getString("instagram_url"));
                settings.add(item);
            }
        }
        return settings;
    }

    private List<Project> readProjects(Connection source) throws SQLException {
        List<Project> projects = new ArrayList<>();
        try (Statement statement = source.createStatement();
             ResultSet rows = statement.executeQuery(
                     "SELECT title, description, technologies, link, repository_url FROM project ORDER BY id")) {
            while (rows.next()) {
                Project project = new Project(
                        rows.getString("title"),
                        rows.getString("description"),
                        rows.getString("technologies"),
                        rows.getString("link"));
                project.setRepositoryUrl(rows.getString("repository_url"));
                projects.add(project);
            }
        }
        return projects;
    }

    private List<Skill> readSkills(Connection source) throws SQLException {
        List<Skill> skills = new ArrayList<>();
        try (Statement statement = source.createStatement();
             ResultSet rows = statement.executeQuery("SELECT name, category, level FROM skill ORDER BY id")) {
            while (rows.next()) {
                skills.add(new Skill(rows.getString("name"), rows.getString("category"), rows.getInt("level")));
            }
        }
        return skills;
    }

    private ResumeDocument readResume(Connection source) throws SQLException {
        try (Statement statement = source.createStatement();
             ResultSet rows = statement.executeQuery("SELECT id, file_name, content FROM resume_document ORDER BY id")) {
            return rows.next()
                    ? new ResumeDocument(rows.getLong("id"), rows.getString("file_name"), rows.getBytes("content"))
                    : null;
        }
    }

    private ProfilePhoto readProfilePhoto(Connection source) throws SQLException {
        try (Statement statement = source.createStatement();
             ResultSet rows = statement.executeQuery("SELECT id, content_type, content FROM profile_photo ORDER BY id")) {
            return rows.next()
                    ? new ProfilePhoto(rows.getLong("id"), rows.getString("content_type"), rows.getBytes("content"))
                    : null;
        }
    }

    public record MigrationResult(
            int settings,
            int projects,
            int skills,
            boolean resumeImported,
            boolean profilePhotoImported) {}
}
