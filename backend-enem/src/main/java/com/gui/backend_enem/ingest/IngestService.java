package com.gui.backend_enem.ingest;

import com.gui.backend_enem.domain.Language;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.LanguageRepository;
import com.gui.backend_enem.repository.QuestionRepository;
import jakarta.persistence.EntityManager;
import java.nio.file.Path;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IngestService {

  private final SnapshotStore store;
  private final QuestionMapper mapper;
  private final QuestionRepository questions;
  private final LanguageRepository languages;
  private final EntityManager em;

  public IngestService(SnapshotStore store, QuestionMapper mapper,
      QuestionRepository questions, LanguageRepository languages, EntityManager em) {
    this.store = store;
    this.mapper = mapper;
    this.questions = questions;
    this.languages = languages;
    this.em = em;
  }

  @Transactional
  public int ingestSnapshot(Snapshot snapshot) {
    int count = 0;
    for (EnemQuestion dto : snapshot.questions()) {
      Language language = dto.language() == null
          ? null : languages.findByValue(dto.language()).orElse(null);
      Question target = questions
          .findByYearAndQuestionIndexAndLanguage((short) dto.year(), (short) dto.index(), language)
          .orElseGet(Question::new);
      if (target.getId() != null) {
        // Bulk-delete children so orphan-removal DELETEs don't race with cascade INSERTs
        em.createQuery("delete from Alternative a where a.question = :q")
            .setParameter("q", target).executeUpdate();
        em.createQuery("delete from QuestionFile f where f.question = :q")
            .setParameter("q", target).executeUpdate();
        // Evict and refresh so the session no longer tracks the now-deleted children
        em.refresh(target);
      }
      questions.save(mapper.toEntity(dto, target));
      count++;
    }
    return count;
  }

  public int ingestAll(Path dir) {
    int total = 0;
    List<Snapshot> all = store.readAll(dir);
    for (Snapshot snapshot : all) {
      total += ingestSnapshot(snapshot);
    }
    return total;
  }
}
