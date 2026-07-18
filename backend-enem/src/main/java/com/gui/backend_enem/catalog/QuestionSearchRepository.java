package com.gui.backend_enem.catalog;

import com.gui.backend_enem.domain.Question;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class QuestionSearchRepository {

  private static final String WHERE = """
      where q.year in (:publishedYears)
        and (cast(:year as smallint) is null or q.year = cast(:year as smallint))
        and (cast(:areaId as bigint) is null or q.area_id = cast(:areaId as bigint))
        and (cast(:habilidadeId as bigint) is null or q.habilidade_id = cast(:habilidadeId as bigint))
        and (cast(:languageId as bigint) is null or q.language_id is null or q.language_id = cast(:languageId as bigint))
        and (cast(:q as text) is null
             or q.search_vector @@ websearch_to_tsquery('portuguese_unaccent', cast(:q as text)))
      """;

  private final EntityManager em;

  public QuestionSearchRepository(EntityManager em) {
    this.em = em;
  }

  @SuppressWarnings("unchecked")
  public List<Question> search(QuestionFilter f, List<Integer> publishedYears, int limit, int offset) {
    Query query = em.createNativeQuery(
        "select q.* from question q " + WHERE
            + " order by q.year desc, q.question_index asc, q.language_id asc nulls first"
            + " limit :limit offset :offset",
        Question.class);
    bind(query, f, publishedYears);
    query.setParameter("limit", limit);
    query.setParameter("offset", offset);
    return query.getResultList();
  }

  public long count(QuestionFilter f, List<Integer> publishedYears) {
    Query query = em.createNativeQuery("select count(*) from question q " + WHERE);
    bind(query, f, publishedYears);
    return ((Number) query.getSingleResult()).longValue();
  }

  private void bind(Query query, QuestionFilter f, List<Integer> publishedYears) {
    query.setParameter("publishedYears", publishedYears);
    query.setParameter("year", f.year());
    query.setParameter("areaId", f.areaId());
    query.setParameter("habilidadeId", f.habilidadeId());
    query.setParameter("languageId", f.languageId());
    query.setParameter("q", f.q());
  }
}
