package com.gui.backend_enem.catalog.dto;

import java.util.UUID;

public record QuestionSummary(
    UUID publicId,
    String title,
    int year,
    int index,
    AreaRef area,
    String language,
    Integer habilidade,
    boolean annulled) {}
