package com.gui.backend_enem.repository;

import com.gui.backend_enem.domain.Language;
import com.gui.backend_enem.domain.Question;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionRepository extends JpaRepository<Question, Long> {
  Optional<Question> findByYearAndQuestionIndexAndLanguage(short year, short questionIndex, Language language);

  java.util.List<Question> findByYear(short year);

  java.util.List<Question> findByYearAndQuestionIndex(short year, short questionIndex);

  Optional<Question> findByPublicId(java.util.UUID publicId);
}
