package dev.portfolio.migration;

import dev.portfolio.model.Project;
import dev.portfolio.repository.ProfilePhotoRepository;
import dev.portfolio.repository.ProjectRepository;
import dev.portfolio.repository.ResumeRepository;
import dev.portfolio.repository.SiteSettingsRepository;
import dev.portfolio.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:migration-target;DB_CLOSE_DELAY=-1",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "portfolio.seed.enabled=false",
                "portfolio.migration.source-url=jdbc:h2:mem:migration-source;DB_CLOSE_DELAY=-1",
                "portfolio.migration.source-username=sa",
                "portfolio.migration.source-password="
        })
class PortfolioDataMigratorTest {
    private static final byte[] RESUME_BYTES = "%PDF-test".getBytes();
    private static final byte[] PHOTO_BYTES = {(byte) 0x89, 'P', 'N', 'G'};

    @Autowired
    private PortfolioDataMigrator migrator;

    @Autowired
    private SiteSettingsRepository settingsRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private ProfilePhotoRepository profilePhotoRepository;

    @BeforeEach
    void prepareDatabases() throws Exception {
        profilePhotoRepository.deleteAll();
        resumeRepository.deleteAll();
        skillRepository.deleteAll();
        projectRepository.deleteAll();
        settingsRepository.deleteAll();

        try (Connection source = DriverManager.getConnection(
                "jdbc:h2:mem:migration-source;DB_CLOSE_DELAY=-1", "sa", "");
             Statement statement = source.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS profile_photo");
            statement.execute("DROP TABLE IF EXISTS resume_document");
            statement.execute("DROP TABLE IF EXISTS project");
            statement.execute("DROP TABLE IF EXISTS skill");
            statement.execute("DROP TABLE IF EXISTS site_settings");
            statement.execute("CREATE TABLE site_settings (id BIGINT PRIMARY KEY, hero_eyebrow VARCHAR(100), hero_title VARCHAR(120), hero_accent VARCHAR(80), hero_subtitle VARCHAR(600), about_title VARCHAR(140), about_text VARCHAR(1200), contact_title VARCHAR(140), contact_text VARCHAR(600), email VARCHAR(180), location VARCHAR(100), linkedin_url VARCHAR(500), github_url VARCHAR(500), instagram_url VARCHAR(500))");
            statement.execute("CREATE TABLE project (id BIGINT PRIMARY KEY, title VARCHAR(120), description VARCHAR(1000), technologies VARCHAR(300), link VARCHAR(500), repository_url VARCHAR(500))");
            statement.execute("CREATE TABLE skill (id BIGINT PRIMARY KEY, name VARCHAR(100), category VARCHAR(60), level INTEGER)");
            statement.execute("CREATE TABLE resume_document (id BIGINT PRIMARY KEY, file_name VARCHAR(180), content BLOB)");
            statement.execute("CREATE TABLE profile_photo (id BIGINT PRIMARY KEY, content_type VARCHAR(32), content BLOB)");
            statement.execute("INSERT INTO site_settings VALUES (1, 'eyebrow', 'title', 'accent', 'subtitle', 'about title', 'about text', 'contact title', 'contact text', 'user@example.com', 'location', 'https://linkedin.example', 'https://github.example', 'https://instagram.example')");
            statement.execute("INSERT INTO project VALUES (1, 'Project', 'Description', 'React', '', 'https://github.example/repo')");
            statement.execute("INSERT INTO skill VALUES (1, 'React', 'Development', 80)");

            try (PreparedStatement resume = source.prepareStatement(
                    "INSERT INTO resume_document VALUES (1, 'resume.pdf', ?)")) {
                resume.setBytes(1, RESUME_BYTES);
                resume.executeUpdate();
            }
            try (PreparedStatement photo = source.prepareStatement(
                    "INSERT INTO profile_photo VALUES (1, 'image/png', ?)")) {
                photo.setBytes(1, PHOTO_BYTES);
                photo.executeUpdate();
            }
        }
    }

    @Test
    void migratesPortfolioRowsAndUploadedFiles() {
        PortfolioDataMigrator.MigrationResult result = migrator.migrate();

        assertEquals(1, result.settings());
        assertEquals(1, result.projects());
        assertEquals(1, result.skills());
        assertTrue(result.resumeImported());
        assertTrue(result.profilePhotoImported());
        assertEquals("https://github.example/repo", projectRepository.findAll().get(0).getRepositoryUrl());
        assertEquals("user@example.com", settingsRepository.findAll().get(0).getEmail());
        assertArrayEquals(RESUME_BYTES, resumeRepository.findById(1L).orElseThrow().getContent());
        assertArrayEquals(PHOTO_BYTES, profilePhotoRepository.findById(1L).orElseThrow().getContent());
    }

    @Test
    void refusesToOverwriteAnyExistingTargetData() {
        projectRepository.save(new Project("Existing", "Keep this", "", ""));

        assertThrows(IllegalStateException.class, () -> migrator.migrate());
        assertEquals(1, projectRepository.count());
        assertFalse(settingsRepository.findAll().stream().anyMatch(item -> "user@example.com".equals(item.getEmail())));
    }
}
