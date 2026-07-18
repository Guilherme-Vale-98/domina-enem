package com.gui.backend_enem.catalog;

import com.gui.backend_enem.catalog.dto.AlternativeDto;
import com.gui.backend_enem.catalog.dto.AnswerResponse;
import com.gui.backend_enem.catalog.dto.AreaRef;
import com.gui.backend_enem.catalog.dto.CompetenciaRef;
import com.gui.backend_enem.catalog.dto.HabilidadeRef;
import com.gui.backend_enem.catalog.dto.QuestionDetail;
import com.gui.backend_enem.catalog.dto.QuestionSummary;
import com.gui.backend_enem.domain.Habilidade;
import com.gui.backend_enem.domain.Question;

public class QuestionResponseMapper {

  private static final String ENEM_DEV_PREFIX = "https://enem.dev/";
  private static final String OVERLAY_PREFIX = "/media/";

  private final String mediaBaseUrl;

  public QuestionResponseMapper(String mediaBaseUrl) {
    String base = mediaBaseUrl;
    while (base.endsWith("/")) {
      base = base.substring(0, base.length() - 1);
    }
    this.mediaBaseUrl = base;
  }

  public QuestionSummary toSummary(Question q) {
    Habilidade h = q.getHabilidade();
    return new QuestionSummary(
        q.getPublicId(), q.getTitle(), q.getYear(), q.getQuestionIndex(),
        new AreaRef(q.getArea().getValue(), q.getArea().getLabel()),
        q.getLanguage() == null ? null : q.getLanguage().getValue(),
        h == null ? null : (int) h.getNumber(),
        q.isAnnulled());
  }

  public QuestionDetail toDetail(Question q) {
    Habilidade h = q.getHabilidade();
    return new QuestionDetail(
        q.getPublicId(), q.getTitle(), q.getYear(), q.getQuestionIndex(),
        new AreaRef(q.getArea().getValue(), q.getArea().getLabel()),
        q.getLanguage() == null ? null : q.getLanguage().getValue(),
        h == null ? null : new HabilidadeRef(h.getNumber(), h.getDescription()),
        h == null ? null : new CompetenciaRef(h.getCompetencia().getNumber(), h.getCompetencia().getDescription()),
        q.isAnnulled(), q.getAnnulmentReason(),
        rewriteContext(q.getContext()),
        q.getAlternativesIntroduction(),
        q.getAlternatives().stream()
            .map(a -> new AlternativeDto(a.getLetter(), a.getText(), rewriteUrl(a.getFile())))
            .toList(),
        q.getFiles().stream().map(f -> rewriteUrl(f.getUrl())).toList());
  }

  public AnswerResponse toAnswer(Question q) {
    return new AnswerResponse(q.getCorrectAlternative(), q.isAnnulled(), q.getAnnulmentReason());
  }

  private String rewriteUrl(String url) {
    if (url == null) {
      return null;
    }
    if (url.startsWith(ENEM_DEV_PREFIX)) {
      return mediaBaseUrl + "/" + url.substring(ENEM_DEV_PREFIX.length());
    }
    if (url.startsWith(OVERLAY_PREFIX)) {
      return mediaBaseUrl + "/" + url.substring(OVERLAY_PREFIX.length());
    }
    return url;
  }

  private String rewriteContext(String context) {
    if (context == null) {
      return null;
    }
    return context
        .replace(ENEM_DEV_PREFIX, mediaBaseUrl + "/")
        .replace("](" + OVERLAY_PREFIX, "](" + mediaBaseUrl + "/");
  }
}
