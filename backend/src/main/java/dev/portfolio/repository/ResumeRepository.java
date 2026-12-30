package dev.portfolio.repository;

import dev.portfolio.model.ResumeDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeRepository extends JpaRepository<ResumeDocument, Long> {
}
