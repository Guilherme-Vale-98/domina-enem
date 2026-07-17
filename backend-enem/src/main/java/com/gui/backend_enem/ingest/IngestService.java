package com.gui.backend_enem.ingest;

import com.gui.backend_enem.domain.Language;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.LanguageRepository;
import com.gui.backend_enem.repository.QuestionRepository;
import jakarta.persistence.EntityManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IngestService {

  private final SnapshotStore store;
  private final QuestionMapper mapper;
  private final QuestionRepository questions;
  private final LanguageRepository languages;
  private final EntityManager em;
  private final ObjectProvider<IngestService> self;

  public IngestService(SnapshotStore store, QuestionMapper mapper,
      QuestionRepository questions, LanguageRepository languages, EntityManager em,
      ObjectProvider<IngestService> self) {
    this.store = store;
    this.mapper = mapper;
    this.questions = questions;
    this.languages = languages;
    this.em = em;
    this.self = self;
  }

  private Question upsert(EnemQuestion dto) {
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
    return mapper.toEntity(dto, target);
  }

  @Transactional
  public int ingestSnapshot(Snapshot snapshot) {
    int count = 0;
    for (EnemQuestion dto : snapshot.questions()) {
      questions.save(upsert(dto));
      count++;
    }
    return count;
  }

  @Transactional
  public int ingestOverlay(Path file) {
    if (!Files.exists(file)) {
      return 0;
    }
    OverlayFile overlay = store.readOverlay(file);
    if (overlay.questions() == null || overlay.questions().isEmpty()) {
      return 0;
    }
    int count = 0;
    for (OverlayQuestion o : overlay.questions()) {
      Question q = upsert(o.toEnemQuestion());
      q.setAnnulled(o.annulled());
      q.setAnnulmentReason(o.annulled() ? o.annulmentReason() : null);
      questions.save(q);
      count++;
    }
    return count;
  }

  public int ingestAll(Path dir) {
    int total = 0;
    List<Snapshot> all = store.readAll(dir);
    for (Snapshot snapshot : all) {
      total += self.getObject().ingestSnapshot(snapshot);
    }
    return total;
  }
}
