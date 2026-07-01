package com.gui.backend_enem;

import static org.assertj.core.api.Assertions.assertThat;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class SchemaMigrationTest {

  @Autowired DataSource dataSource;

  @Test
  void migrationCreatesAllTables() {
    var jdbc = new JdbcTemplate(dataSource);
    var tables = jdbc.queryForList(
        "select table_name from information_schema.tables where table_schema = 'public'",
        String.class);
    assertThat(tables).contains(
        "discipline", "language", "question", "alternative", "question_file");
  }

  @Test
  void questionHasNullsNotDistinctNaturalKey() {
    var jdbc = new JdbcTemplate(dataSource);
    Integer count = jdbc.queryForObject(
        "select count(*) from pg_constraint where conname = 'uq_question_natural'",
        Integer.class);
    assertThat(count).isEqualTo(1);
  }
}
