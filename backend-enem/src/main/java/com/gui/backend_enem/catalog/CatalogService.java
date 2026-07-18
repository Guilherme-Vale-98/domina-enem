package com.gui.backend_enem.catalog;

import com.gui.backend_enem.catalog.dto.AnswerResponse;
import com.gui.backend_enem.catalog.dto.HabilidadeRef;
import com.gui.backend_enem.catalog.dto.LanguageRef;
import com.gui.backend_enem.catalog.dto.LookupArea;
import com.gui.backend_enem.catalog.dto.LookupCompetencia;
import com.gui.backend_enem.catalog.dto.Lookups;
import com.gui.backend_enem.catalog.dto.PageResponse;
import com.gui.backend_enem.catalog.dto.QuestionDetail;
import com.gui.backend_enem.catalog.dto.QuestionSummary;
import com.gui.backend_enem.config.AppProperties;
import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Habilidade;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.AreaRepository;
import com.gui.backend_enem.repository.CompetenciaRepository;
import com.gui.backend_enem.repository.HabilidadeRepository;
import com.gui.backend_enem.repository.LanguageRepository;
import com.gui.backend_enem.repository.QuestionRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogService {

  private static final List<String> AREA_ORDER =
      List.of("linguagens", "ciencias-humanas", "ciencias-natureza", "matematica");
  private static final List<String> LANGUAGE_SLUGS = List.of("ingles", "espanhol");
  private static final Map<String, String> LANGUAGE_LABELS =
      Map.of("ingles", "Inglês", "espanhol", "Español");
  private static final long NO_MATCH = -1L;

  private final QuestionSearchRepository search;
  private final QuestionRepository questions;
  private final AreaRepository areas;
  private final CompetenciaRepository competencias;
  private final HabilidadeRepository habilidades;
  private final LanguageRepository languages;
  private final QuestionResponseMapper mapper;
  private final AppProperties props;

  public CatalogService(QuestionSearchRepository search, QuestionRepository questions,
      AreaRepository areas, CompetenciaRepository competencias, HabilidadeRepository habilidades,
      LanguageRepository languages, QuestionResponseMapper mapper, AppProperties props) {
    this.search = search;
    this.questions = questions;
    this.areas = areas;
    this.competencias = competencias;
    this.habilidades = habilidades;
    this.languages = languages;
    this.mapper = mapper;
    this.props = props;
  }

  public PageResponse<QuestionSummary> getQuestions(Integer year, String area, Integer habilidade,
      String language, String q, int page, int size) {
    SearchResult result = searchValidated(year, area, habilidade, language, q, page, size);
    List<QuestionSummary> content = result.questions().stream().map(mapper::toSummary).toList();
    return new PageResponse<>(content, page, size, result.total(), totalPages(result.total(), size));
  }

  public PageResponse<QuestionDetail> getQuestionsDetailed(Integer year, String area,
      Integer habilidade, String language, String q, int page, int size) {
    SearchResult result = searchValidated(year, area, habilidade, language, q, page, size);
    List<QuestionDetail> content = result.questions().stream().map(mapper::toDetail).toList();
    return new PageResponse<>(content, page, size, result.total(), totalPages(result.total(), size));
  }

  private int totalPages(long total, int size) {
    return (int) ((total + size - 1) / size);
  }

  private record SearchResult(List<Question> questions, long total) {}

  private SearchResult searchValidated(Integer year, String area, Integer habilidade,
      String language, String q, int page, int size) {
    if (page < 0) {
      throw new InvalidFilterException("page must be >= 0");
    }
    if (size < 1 || size > 100) {
      throw new InvalidFilterException("size must be between 1 and 100");
    }
    if (year != null && !props.getPublishedYears().contains(year)) {
      throw new InvalidFilterException("year " + year + " is not available");
    }
    Long areaId = null;
    Area areaEntity = null;
    if (area != null) {
      areaEntity = areas.findByValue(area)
          .orElseThrow(() -> new InvalidFilterException("unknown area: " + area));
      areaId = areaEntity.getId();
    }
    Long habilidadeId = null;
    if (habilidade != null) {
      if (areaEntity == null) {
        throw new InvalidFilterException("habilidade requires area");
      }
      if (habilidade < 1 || habilidade > 30) {
        throw new InvalidFilterException("habilidade must be between 1 and 30");
      }
      habilidadeId = habilidades.findByAreaAndNumber(areaEntity, habilidade.shortValue())
          .map(Habilidade::getId)
          .orElseThrow(() -> new InvalidFilterException(
              "unknown habilidade " + habilidade + " for area " + area));
    }
    Long languageId = null;
    if (language != null) {
      if (!LANGUAGE_SLUGS.contains(language)) {
        throw new InvalidFilterException("unknown language: " + language);
      }
      languageId = languages.findByValue(language)
          .map(l -> l.getId())
          .orElse(NO_MATCH);
    }
    String query = (q == null || q.isBlank()) ? null : q.trim();

    QuestionFilter filter = new QuestionFilter(year, areaId, habilidadeId, languageId, query);
    List<Integer> published = props.getPublishedYears();
    long total = search.count(filter, published);
    List<Question> found = search.search(filter, published, size, page * size);
    return new SearchResult(found, total);
  }

  public QuestionDetail getQuestion(UUID publicId) {
    return mapper.toDetail(loadPublished(publicId));
  }

  public AnswerResponse getAnswer(UUID publicId) {
    return mapper.toAnswer(loadPublished(publicId));
  }

  public Lookups getLookups() {
    List<Integer> years = props.getPublishedYears().stream()
        .sorted(Comparator.reverseOrder())
        .toList();
    List<LanguageRef> languageRefs = languages.findAll().stream()
        .sorted(Comparator.comparing(l -> l.getValue()))
        .map(l -> new LanguageRef(l.getValue(),
            LANGUAGE_LABELS.getOrDefault(l.getValue(), l.getLabel())))
        .toList();
    List<LookupArea> areaTree = AREA_ORDER.stream()
        .map(slug -> areas.findByValue(slug).orElse(null))
        .filter(a -> a != null)
        .map(this::toLookupArea)
        .toList();
    return new Lookups(years, languageRefs, areaTree);
  }

  private LookupArea toLookupArea(Area area) {
    List<LookupCompetencia> comps = competencias.findByAreaOrderByNumber(area).stream()
        .map(c -> new LookupCompetencia(c.getNumber(), c.getDescription(),
            habilidades.findByCompetenciaOrderByNumber(c).stream()
                .map(h -> new HabilidadeRef(h.getNumber(), h.getDescription()))
                .toList()))
        .toList();
    return new LookupArea(area.getValue(), area.getLabel(), comps);
  }

  private Question loadPublished(UUID publicId) {
    Question q = questions.findByPublicId(publicId)
        .orElseThrow(() -> new NotFoundException("question not found: " + publicId));
    if (!props.getPublishedYears().contains((int) q.getYear())) {
      throw new NotFoundException("question not found: " + publicId);
    }
    return q;
  }
}
