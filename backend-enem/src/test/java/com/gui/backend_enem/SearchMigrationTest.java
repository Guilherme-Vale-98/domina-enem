package com.gui.backend_enem;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class SearchMigrationTest {

  @Autowired JdbcTemplate jdbc;

  private long insertQuestion(String title, String context) {
    return jdbc.queryForObject(
        "insert into question (public_id, year, question_index, title, context, created_at, updated_at) "
            + "values (?, 2099, (select coalesce(max(question_index),0)+1 from question where year=2099), ?, ?, now(), now()) returning id",
        Long.class, UUID.randomUUID(), title, context);
  }

  @Test
  void searchVectorColumnAndIndexExist() {
    Integer col = jdbc.queryForObject(
        "select count(*) from information_schema.columns where table_name='question' and column_name='search_vector'",
        Integer.class);
    Integer idx = jdbc.queryForObject(
        "select count(*) from pg_indexes where tablename='question' and indexname='idx_question_search'",
        Integer.class);
    assertThat(col).isEqualTo(1);
    assertThat(idx).isEqualTo(1);
  }

  @Test
  void searchIsAccentInsensitiveAndStemmed() {
    long id = insertQuestion("Fotossíntese", "A interpretação de gráficos sobre fotossíntese.");

    Integer accentless = jdbc.queryForObject(
        "select count(*) from question where id=? and search_vector @@ websearch_to_tsquery('portuguese_unaccent','fotossintese')",
        Integer.class, id);
    Integer stemmed = jdbc.queryForObject(
        "select count(*) from question where id=? and search_vector @@ websearch_to_tsquery('portuguese_unaccent','grafico')",
        Integer.class, id);
    Integer miss = jdbc.queryForObject(
        "select count(*) from question where id=? and search_vector @@ websearch_to_tsquery('portuguese_unaccent','trigonometria')",
        Integer.class, id);

    assertThat(accentless).isEqualTo(1);
    assertThat(stemmed).isEqualTo(1);
    assertThat(miss).isZero();
  }
}
