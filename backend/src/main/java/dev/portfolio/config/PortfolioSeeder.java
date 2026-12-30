package dev.portfolio.config;

import dev.portfolio.model.Project;
import dev.portfolio.model.SiteSettings;
import dev.portfolio.model.Skill;
import dev.portfolio.repository.ProjectRepository;
import dev.portfolio.repository.SiteSettingsRepository;
import dev.portfolio.repository.SkillRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PortfolioSeeder {
    @Bean
    CommandLineRunner seedPortfolio(
            SiteSettingsRepository settings,
            ProjectRepository projects,
            SkillRepository skills,
            @Value("${portfolio.seed.enabled:true}") boolean seedEnabled) {
        return args -> {
            if (!seedEnabled || settings.count() > 0) return;

            SiteSettings profile = new SiteSettings();
            profile.setHeroEyebrow("INDEPENDENT DESIGNER & DEVELOPER");
            profile.setHeroTitle("Making digital feel");
            profile.setHeroAccent("more human.");
            profile.setHeroSubtitle("I’m Your Name — a multidisciplinary creator building thoughtful digital experiences, brands, and products for a better-connected world.");
            profile.setAboutTitle("Good work starts with a good question.");
            profile.setAboutText("I partner with people who care about the details. From the first sketch to the final line of code, I bring a curious mind and a hands-on approach to every challenge.");
            profile.setContactTitle("Have something good in mind?");
            profile.setContactText("I’m always up for a thoughtful conversation, a challenging problem, or a really good cup of coffee.");
            profile.setEmail("hello@yourname.com");
            profile.setLocation("BROOKLYN, NY");
            settings.save(profile);

            projects.save(new Project("Field Notes", "A calmer way to collect ideas and make sense of the things that inspire you.", "Product design, React", ""));
            projects.save(new Project("Goodweather", "A fresh identity and digital home for a community-minded neighborhood café.", "Brand identity, Web design", ""));
            projects.save(new Project("Common Ground", "Helping local growers and curious cooks find their way to one another.", "Strategy, UX, React", ""));

            skills.save(new Skill("Product design", "DESIGN", 90));
            skills.save(new Skill("Visual identity", "BRANDING", 82));
            skills.save(new Skill("React", "DEVELOPMENT", 76));
            skills.save(new Skill("Prototyping", "DESIGN", 88));
            skills.save(new Skill("Spring Boot", "DEVELOPMENT", 64));
        };
    }
}
