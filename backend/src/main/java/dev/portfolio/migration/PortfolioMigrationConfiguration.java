package dev.portfolio.migration;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

@Configuration
public class PortfolioMigrationConfiguration {
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    @ConditionalOnProperty(name = "portfolio.migration.enabled", havingValue = "true")
    CommandLineRunner migratePortfolioData(PortfolioDataMigrator migrator) {
        return args -> {
            PortfolioDataMigrator.MigrationResult result = migrator.migrate();
            System.out.printf(
                    "Imported settings=%d, projects=%d, skills=%d, resume=%s, profilePhoto=%s%n",
                    result.settings(),
                    result.projects(),
                    result.skills(),
                    result.resumeImported(),
                    result.profilePhotoImported());
        };
    }
}
