package com.gui.backend_enem.catalog.dto;

import java.util.List;
import java.util.UUID;

public record QuestionDetail(
    UUID publicId,
    String title,
    int year,
    int index,
    AreaRef area,
    String language,
    HabilidadeRef habilidade,
    CompetenciaRef competencia,
    boolean annulled,
    String annulmentReason,
    String context,
    String alternativesIntroduction,
    List<AlternativeDto> alternatives,
    List<String> files) {}
