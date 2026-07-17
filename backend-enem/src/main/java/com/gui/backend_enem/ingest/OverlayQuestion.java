package com.gui.backend_enem.ingest;

import java.util.List;

public record OverlayQuestion(
    String title, int index, String discipline, String language, int year,
    String context, List<String> files, String correctAlternative,
    String alternativesIntroduction, List<EnemAlternative> alternatives,
    Boolean annulled, String annulmentReason) {

  public OverlayQuestion {
    annulled = annulled != null && annulled;
  }

  public EnemQuestion toEnemQuestion() {
    return new EnemQuestion(title, index, discipline, language, year, context,
        files, correctAlternative, alternativesIntroduction, alternatives);
  }
}
