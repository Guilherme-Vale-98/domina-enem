package com.gui.backend_enem.ingest;

import java.util.List;

public record EnemQuestion(
    String title, int index, String discipline, String language, int year,
    String context, List<String> files, String correctAlternative,
    String alternativesIntroduction, List<EnemAlternative> alternatives) {}
