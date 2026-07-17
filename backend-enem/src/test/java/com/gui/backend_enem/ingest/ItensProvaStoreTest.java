package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItensProvaStoreTest {

  private final ItensProvaStore store = new ItensProvaStore();

  private List<ItemRow> rows() {
    return store.read(Path.of("src/test/resources/fixtures/itens_prova_mini.csv"));
  }

  @Test
  void parsesEveryRowWithAllFields() {
    List<ItemRow> rows = rows();

    assertThat(rows).hasSize(6);
    ItemRow first = rows.get(0);
    assertThat(first.position()).isEqualTo(1);
    assertThat(first.area()).isEqualTo("LC");
    assertThat(first.itemId()).isEqualTo(111L);
    assertThat(first.gabarito()).isEqualTo("A");
    assertThat(first.habilidade()).isEqualTo(14);
    assertThat(first.abandoned()).isFalse();
    assertThat(first.adapted()).isFalse();
    assertThat(first.cor()).isEqualTo("AZUL");
    assertThat(first.prova()).isEqualTo("1201");
    assertThat(first.lingua()).isEqualTo("0");
  }

  @Test
  void decodesLatin1AccentsRatherThanMangling() {
    ItemRow annulled = rows().stream().filter(ItemRow::abandoned).findFirst().orElseThrow();

    assertThat(annulled.position()).isEqualTo(3);
    assertThat(annulled.gabarito()).isEqualTo("X");
    assertThat(annulled.motivo()).isEqualTo("Exclusão pedagógica");
  }

  @Test
  void annulmentDoesNotImplyAVoidedGabarito() {
    List<ItemRow> annulled = rows().stream().filter(ItemRow::abandoned).toList();

    assertThat(annulled).hasSize(2);
    assertThat(annulled).extracting(ItemRow::gabarito).containsExactly("X", "D");
    assertThat(annulled.get(1).motivo()).isEqualTo("Bis<0,01 e Problemas na convergência");
  }

  @Test
  void flagsAdaptedAndBlankLingua() {
    List<ItemRow> rows = rows();

    assertThat(rows.get(1).lingua()).isEmpty();
    assertThat(rows.get(3).adapted()).isTrue();
  }

  @Test
  void readAllKeysByYearFromFilename() {
    var byYear = store.readAll(Path.of("src/test/resources/fixtures/microdados-mini"));

    assertThat(byYear).containsOnlyKeys(2023);
    assertThat(byYear.get(2023)).hasSize(6);
  }

  @Test
  void readsYearsWithoutInItemAdaptadoColumn() {
    List<ItemRow> rows =
        store.read(Path.of("src/test/resources/fixtures/itens_prova_2010_mini.csv"));

    assertThat(rows).hasSize(3);
    assertThat(rows).allMatch(row -> !row.adapted());
    assertThat(rows.get(1).motivo()).isEqualTo("Exclusão pedagógica");
  }

  @Test
  void readAllSkipsMalformedYearButLoadsTheRest() {
    var byYear = store.readAll(Path.of("src/test/resources/fixtures/microdados-mixed"));

    assertThat(byYear).containsOnlyKeys(2010);
    assertThat(byYear.get(2010)).hasSize(3);
  }
}
