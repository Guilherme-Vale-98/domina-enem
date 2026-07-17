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
        "area", "language", "question", "alternative", "question_file");
  }

  @Test
  void questionHasNullsNotDistinctNaturalKey() {
    var jdbc = new JdbcTemplate(dataSource);
    Integer count = jdbc.queryForObject(
        "select count(*) from pg_constraint where conname = 'uq_question_natural'",
        Integer.class);
    assertThat(count).isEqualTo(1);
  }

  @Test
  void renamesDisciplineToAreaAndIndexesForeignKeys() {
    var jdbc = new JdbcTemplate(dataSource);
    Integer area = jdbc.queryForObject(
        "select count(*) from information_schema.tables where table_name = 'area'", Integer.class);
    assertThat(area).isEqualTo(1);

    Integer discipline = jdbc.queryForObject(
        "select count(*) from information_schema.tables where table_name = 'discipline'", Integer.class);
    assertThat(discipline).isZero();

    Integer areaColumn = jdbc.queryForObject(
        "select count(*) from information_schema.columns "
            + "where table_name = 'question' and column_name = 'area_id'", Integer.class);
    assertThat(areaColumn).isEqualTo(1);

    Integer childIndexes = jdbc.queryForObject(
        "select count(*) from pg_indexes where indexname in "
            + "('idx_alternative_question', 'idx_question_file_question')", Integer.class);
    assertThat(childIndexes).isEqualTo(2);
  }
}
