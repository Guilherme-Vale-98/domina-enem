package com.gui.backend_enem.ingest;

import com.gui.backend_enem.domain.Alternative;
import com.gui.backend_enem.domain.Discipline;
import com.gui.backend_enem.domain.Language;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.domain.QuestionFile;
import com.gui.backend_enem.repository.DisciplineRepository;
import com.gui.backend_enem.repository.LanguageRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class QuestionMapper {

  private final DisciplineRepository disciplines;
  private final LanguageRepository languages;

  public QuestionMapper(DisciplineRepository disciplines, LanguageRepository languages) {
    this.disciplines = disciplines;
    this.languages = languages;
  }

  public Question toEntity(EnemQuestion dto, Question target) {
    if (target.getPublicId() == null) {
      target.setPublicId(UUID.randomUUID());
    }
    if (target.getCreatedAt() == null) {
      target.setCreatedAt(Instant.now());
    }
    target.setUpdatedAt(Instant.now());
    target.setYear((short) dto.year());
    target.setQuestionIndex((short) dto.index());
    target.setTitle(dto.title());
    target.setContext(dto.context());
    target.setAlternativesIntroduction(dto.alternativesIntroduction());
    target.setCorrectAlternative(dto.correctAlternative());
    target.setDiscipline(resolveDiscipline(dto.discipline()));
    target.setLanguage(resolveLanguage(dto.language()));

    target.clearAlternatives();
    if (dto.alternatives() != null) {
      for (EnemAlternative a : dto.alternatives()) {
        Alternative entity = new Alternative();
        entity.setLetter(a.letter());
        entity.setText(a.text());
        entity.setFile(a.file());
        entity.setCorrect(a.isCorrect());
        target.addAlternative(entity);
      }
    }

    target.clearFiles();
    List<String> files = dto.files();
    if (files != null) {
      for (short i = 0; i < files.size(); i++) {
        QuestionFile file = new QuestionFile();
        file.setUrl(files.get(i));
        file.setPosition(i);
        target.addFile(file);
      }
    }
    return target;
  }

  private Discipline resolveDiscipline(String value) {
    if (value == null) {
      return null;
    }
    return disciplines.findByValue(value)
        .orElseGet(() -> disciplines.save(new Discipline(value, value)));
  }

  private Language resolveLanguage(String value) {
    if (value == null) {
      return null;
    }
    return languages.findByValue(value)
        .orElseGet(() -> languages.save(new Language(value, value)));
  }
}
