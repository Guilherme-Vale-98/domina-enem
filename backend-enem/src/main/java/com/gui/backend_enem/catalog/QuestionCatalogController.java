package com.gui.backend_enem.catalog;

import com.gui.backend_enem.catalog.dto.AnswerResponse;
import com.gui.backend_enem.catalog.dto.Lookups;
import com.gui.backend_enem.catalog.dto.PageResponse;
import com.gui.backend_enem.catalog.dto.QuestionDetail;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class QuestionCatalogController {

  private final CatalogService service;

  public QuestionCatalogController(CatalogService service) {
    this.service = service;
  }

  @GetMapping("/questions")
  public PageResponse<?> list(
      @RequestParam(required = false) Integer year,
      @RequestParam(required = false) String area,
      @RequestParam(required = false) Integer habilidade,
      @RequestParam(required = false) String language,
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "summary") String view) {
    if ("summary".equals(view)) {
      return service.getQuestions(year, area, habilidade, language, q, page, size);
    }
    if ("full".equals(view)) {
      return service.getQuestionsDetailed(year, area, habilidade, language, q, page, size);
    }
    throw new InvalidFilterException("unknown view: " + view);
  }

  @GetMapping("/questions/{publicId}")
  public QuestionDetail detail(@PathVariable UUID publicId) {
    return service.getQuestion(publicId);
  }

  @GetMapping("/questions/{publicId}/answer")
  public AnswerResponse answer(@PathVariable UUID publicId) {
    return service.getAnswer(publicId);
  }

  @GetMapping("/lookups")
  public Lookups lookups() {
    return service.getLookups();
  }
}
