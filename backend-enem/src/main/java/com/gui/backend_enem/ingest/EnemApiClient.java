package com.gui.backend_enem.ingest;

import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class EnemApiClient {

  private final RestClient http;

  public EnemApiClient(@Qualifier("enemRestClient") RestClient http) {
    this.http = http;
  }

  public List<Integer> listExamYears() {
    ExamSummary[] summaries = http.get().uri("/exams").retrieve().body(ExamSummary[].class);
    return summaries == null
        ? List.of()
        : java.util.Arrays.stream(summaries).map(ExamSummary::year).toList();
  }

  public ExamMeta getExam(int year) {
    return http.get().uri("/exams/{year}", year).retrieve().body(ExamMeta.class);
  }

  public EnemQuestionPage listQuestions(int year, int limit, int offset, String language) {
    return http.get()
        .uri(uriBuilder -> {
          var b = uriBuilder.path("/exams/{year}/questions")
              .queryParam("limit", limit)
              .queryParam("offset", offset);
          if (language != null) {
            b = b.queryParam("language", language);
          }
          return b.build(year);
        })
        .retrieve()
        .body(EnemQuestionPage.class);
  }

  public record ExamSummary(int year) {}
}
