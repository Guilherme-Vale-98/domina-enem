package com.gui.backend_enem.ingest;

import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Habilidade;
import com.gui.backend_enem.domain.Language;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.AreaRepository;
import com.gui.backend_enem.repository.HabilidadeRepository;
import com.gui.backend_enem.repository.LanguageRepository;
import com.gui.backend_enem.repository.QuestionRepository;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaggingService {

  private static final Logger log = LoggerFactory.getLogger(TaggingService.class);
  private static final double MIN_MATCH_RATIO = 0.90;
  private static final int MIN_COMPARABLE = 3;
  private static final int MAX_OFFSET = 180;
  private static final String VOIDED_GABARITO = "X";

  private static String emptyToNull(String s) {
    return s == null || s.isBlank() ? null : s;
  }

  private static final Map<String, String> AREA_SLUG = Map.of(
      "LC", "linguagens",
      "CH", "ciencias-humanas",
      "CN", "ciencias-natureza",
      "MT", "matematica");

  private final ItensProvaStore store;
  private final QuestionRepository questions;
  private final AreaRepository areas;
  private final HabilidadeRepository habilidades;
  private final LanguageRepository languages;
  private final ObjectProvider<TaggingService> self;

  public TaggingService(ItensProvaStore store, QuestionRepository questions,
      AreaRepository areas, HabilidadeRepository habilidades,
      LanguageRepository languages, ObjectProvider<TaggingService> self) {
    this.store = store;
    this.questions = questions;
    this.areas = areas;
    this.habilidades = habilidades;
    this.languages = languages;
    this.self = self;
  }

  public List<TagResult> tagAll(Path microdadosDir) {
    List<TagResult> all = new ArrayList<>();
    for (Map.Entry<Integer, List<ItemRow>> e : store.readAll(microdadosDir).entrySet()) {
      all.addAll(self.getObject().tagYear(e.getKey(), e.getValue()));
    }
    return all;
  }

  private static boolean votable(ItemRow r) {
    return !r.abandoned() && r.lingua().isEmpty() && !VOIDED_GABARITO.equals(r.gabarito());
  }

  @Transactional
  public List<TagResult> tagYear(int year, List<ItemRow> rows) {
    Map<String, Map<String, List<ItemRow>>> byAreaThenProva = new LinkedHashMap<>();
    for (ItemRow r : rows) {
      if (r.adapted()) {
        continue;
      }
      if (!AREA_SLUG.containsKey(r.area())) {
        continue;
      }
      byAreaThenProva
          .computeIfAbsent(r.area(), k -> new LinkedHashMap<>())
          .computeIfAbsent(r.prova(), k -> new ArrayList<>())
          .add(r);
    }

    Map<Integer, String> devGabByIndex = new LinkedHashMap<>();
    for (Question q : questions.findByYear((short) year)) {
      if (q.getLanguage() == null) {
        devGabByIndex.put((int) q.getQuestionIndex(), q.getCorrectAlternative());
      }
    }

    List<TagResult> results = new ArrayList<>();
    for (Map.Entry<String, Map<String, List<ItemRow>>> areaEntry : byAreaThenProva.entrySet()) {
      results.add(tagArea(year, areaEntry.getKey(), areaEntry.getValue(), devGabByIndex));
    }
    return results;
  }

  private TagResult tagArea(int year, String sgArea, Map<String, List<ItemRow>> provas,
      Map<Integer, String> devGabByIndex) {
    String best = null;
    int bestMatched = 0;
    int bestTotal = 0;
    int bestOffset = 0;
    double bestRatio = -1.0;

    for (Map.Entry<String, List<ItemRow>> p : provas.entrySet()) {
      int pOffset = 0;
      int pMatched = -1;
      int pTotal = 0;
      for (int offset = -MAX_OFFSET; offset <= MAX_OFFSET; offset++) {
        int matched = 0;
        int total = 0;
        for (ItemRow r : p.getValue()) {
          if (!votable(r)) {
            continue;
          }
          int idx = r.position() + offset;
          if (!devGabByIndex.containsKey(idx)) {
            continue;
          }
          total++;
          if (r.gabarito().equals(devGabByIndex.get(idx))) {
            matched++;
          }
        }
        if (total < MIN_COMPARABLE) {
          continue;
        }
        if (matched > pMatched || (matched == pMatched && Math.abs(offset) < Math.abs(pOffset))) {
          pOffset = offset;
          pMatched = matched;
          pTotal = total;
        }
      }
      if (pMatched < 0) {
        continue;
      }
      double ratio = (double) pMatched / pTotal;
      boolean better = ratio > bestRatio
          || (ratio == bestRatio && pTotal > bestTotal)
          || (ratio == bestRatio && pTotal == bestTotal && Math.abs(pOffset) < Math.abs(bestOffset));
      if (better) {
        best = p.getKey();
        bestMatched = pMatched;
        bestTotal = pTotal;
        bestOffset = pOffset;
        bestRatio = ratio;
      }
    }

    boolean ok = best != null && bestRatio >= MIN_MATCH_RATIO;
    if (!ok) {
      log.warn("ENEM {} {}: no booklet matched (best {}/{}); tagging nothing",
          year, sgArea, bestMatched, bestTotal);
      return new TagResult(year, sgArea, best, bestMatched, bestTotal, 0, false);
    }

    Area area = areas.findByValue(AREA_SLUG.get(sgArea)).orElseThrow(
        () -> new IllegalStateException("Area " + AREA_SLUG.get(sgArea) + " missing; run --app.task=matriz first"));

    int tagged = 0;
    for (ItemRow r : provas.get(best)) {
      if (!r.lingua().isEmpty()) {
        continue;
      }
      Optional<Question> found = questions
          .findByYearAndQuestionIndexAndLanguage((short) year, (short) (r.position() + bestOffset), null);
      if (found.isEmpty()) {
        continue;
      }
      Question q = found.get();
      q.setArea(area);
      Optional<Habilidade> h = habilidades.findByAreaAndNumber(area, (short) r.habilidade());
      h.ifPresent(q::setHabilidade);

      q.setAnnulled(r.abandoned());
      q.setAnnulmentReason(r.abandoned() ? emptyToNull(r.motivo()) : null);
      q.setCorrectAlternative(VOIDED_GABARITO.equals(r.gabarito()) ? null : r.gabarito());

      questions.save(q);
      tagged++;
    }

    if (sgArea.equals("LC")) {
      tagLingua(year, provas.get(best), area, bestOffset);
    }

    log.info("ENEM {} {}: booklet {} offset {} matched {}/{}, tagged {}",
        year, sgArea, best, bestOffset, bestMatched, bestTotal, tagged);
    return new TagResult(year, sgArea, best, bestMatched, bestTotal, tagged, true);
  }

  static Map<String, String> resolveLinguaPolarity(
      List<ItemRow> alignedLinguaRows,
      Map<Integer, String> inglesGabaritoByPos,
      Map<Integer, String> espanholGabaritoByPos) {
    Map<String, Set<String>> votes = new LinkedHashMap<>();
    for (ItemRow r : alignedLinguaRows) {
      String ing = inglesGabaritoByPos.get(r.position());
      String esp = espanholGabaritoByPos.get(r.position());
      if (ing == null || esp == null || ing.equals(esp)) {
        continue;
      }
      if (r.gabarito().equals(ing)) {
        votes.computeIfAbsent(r.lingua(), k -> new LinkedHashSet<>()).add("ingles");
      } else if (r.gabarito().equals(esp)) {
        votes.computeIfAbsent(r.lingua(), k -> new LinkedHashSet<>()).add("espanhol");
      }
    }
    Map<String, String> polarity = new LinkedHashMap<>();
    for (Map.Entry<String, Set<String>> e : votes.entrySet()) {
      if (e.getValue().size() == 1) {
        polarity.put(e.getKey(), e.getValue().iterator().next());
      }
    }
    return polarity.size() == 2 && new HashSet<>(polarity.values()).size() == 2
        ? polarity : Map.of();
  }

  private void tagLingua(int year, List<ItemRow> alignedRows, Area area, int offset) {
    List<ItemRow> linguaRows = new ArrayList<>();
    for (ItemRow r : alignedRows) {
      if (!r.lingua().isEmpty()) {
        linguaRows.add(r);
      }
    }
    if (linguaRows.isEmpty()) {
      return;
    }
    Map<Integer, String> ing = new LinkedHashMap<>();
    Map<Integer, String> esp = new LinkedHashMap<>();
    for (Question q : questions.findByYear((short) year)) {
      if (q.getLanguage() == null) {
        continue;
      }
      String slug = q.getLanguage().getValue();
      int inepPos = (int) q.getQuestionIndex() - offset;
      if ("ingles".equals(slug)) {
        ing.put(inepPos, q.getCorrectAlternative());
      } else if ("espanhol".equals(slug)) {
        esp.put(inepPos, q.getCorrectAlternative());
      }
    }
    Map<String, String> polarity = resolveLinguaPolarity(linguaRows, ing, esp);
    if (polarity.isEmpty()) {
      log.info("ENEM {} LC: língua polarity undecidable; leaving língua language unchanged", year);
    }

    Map<Integer, List<ItemRow>> byPos = new LinkedHashMap<>();
    for (ItemRow r : linguaRows) {
      byPos.computeIfAbsent(r.position(), k -> new ArrayList<>()).add(r);
    }

    for (Map.Entry<Integer, List<ItemRow>> e : byPos.entrySet()) {
      int pos = e.getKey();
      int devIndex = pos + offset;
      List<ItemRow> posRows = e.getValue();
      for (Question q : questions.findByYearAndQuestionIndex((short) year, (short) devIndex)) {
        q.setArea(area);

        String g = q.getCorrectAlternative();
        List<ItemRow> matches = new ArrayList<>();
        if (g != null) {
          for (ItemRow r : posRows) {
            if (g.equals(r.gabarito())) {
              matches.add(r);
            }
          }
        }

        if (matches.size() != 1) {
          if (g != null) {
            log.info("ENEM {} LC pos {}: gabarito {} undecidable ({} matches); manual review", year, pos, g, matches.size());
          }
          questions.save(q);
          continue;
        }

        ItemRow match = matches.get(0);
        if (match.habilidade() > 0) {
          habilidades.findByAreaAndNumber(area, (short) match.habilidade()).ifPresent(q::setHabilidade);
        }

        if (q.getLanguage() == null && !polarity.isEmpty()) {
          String slug = polarity.get(match.lingua());
          if (slug != null) {
            Optional<Language> lang = languages.findByValue(slug);
            if (lang.isPresent()) {
              if (questions.findByYearAndQuestionIndexAndLanguage((short) year, (short) devIndex, lang.get()).isPresent()) {
                log.warn("ENEM {} LC pos {}: (year,pos,{}) already exists; skipping to avoid natural-key collision", year, pos, slug);
              } else {
                q.setLanguage(lang.get());
                log.info("ENEM {} LC pos {}: corrected língua language null -> {}", year, pos, slug);
              }
            }
          }
        }

        questions.save(q);
      }
    }
  }
}
