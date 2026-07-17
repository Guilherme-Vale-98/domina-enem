package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LinguaPolarityTest {

  private ItemRow lingua(int pos, String gab, String tpLingua) {
    return new ItemRow(pos, "LC", 1000L + pos, gab, 1, false, "", false, "AZUL", "9001", tpLingua);
  }

  @Test
  void derivesPolarityFromDiscriminatingAnchors() {
    List<ItemRow> rows = List.of(
        lingua(1, "A", "0"), lingua(1, "B", "1"),
        lingua(2, "C", "0"), lingua(2, "D", "1"));

    Map<Integer, String> ing = new LinkedHashMap<>();
    ing.put(1, "A");
    ing.put(2, "C");
    Map<Integer, String> esp = new LinkedHashMap<>();
    esp.put(1, "B");
    esp.put(2, "D");

    Map<String, String> polarity = TaggingService.resolveLinguaPolarity(rows, ing, esp);

    assertThat(polarity).containsExactlyInAnyOrderEntriesOf(Map.of("0", "ingles", "1", "espanhol"));
  }

  @Test
  void emptyWhenOnlyNonDiscriminatingAnchor() {
    List<ItemRow> rows = List.of(
        lingua(1, "A", "0"), lingua(1, "A", "1"));

    Map<Integer, String> ing = Map.of(1, "A");
    Map<Integer, String> esp = Map.of(1, "A");

    Map<String, String> polarity = TaggingService.resolveLinguaPolarity(rows, ing, esp);

    assertThat(polarity).isEmpty();
  }

  @Test
  void emptyWhenContradictory() {
    List<ItemRow> rows = List.of(
        lingua(1, "A", "0"), lingua(1, "B", "1"),
        lingua(2, "D", "0"), lingua(2, "C", "1"));

    Map<Integer, String> ing = new LinkedHashMap<>();
    ing.put(1, "A");
    ing.put(2, "C");
    Map<Integer, String> esp = new LinkedHashMap<>();
    esp.put(1, "B");
    esp.put(2, "D");

    Map<String, String> polarity = TaggingService.resolveLinguaPolarity(rows, ing, esp);

    assertThat(polarity).isEmpty();
  }
}
