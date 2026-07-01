package com.gui.backend_enem.repository;

import com.gui.backend_enem.domain.Language;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LanguageRepository extends JpaRepository<Language, Long> {
  Optional<Language> findByValue(String value);
}
