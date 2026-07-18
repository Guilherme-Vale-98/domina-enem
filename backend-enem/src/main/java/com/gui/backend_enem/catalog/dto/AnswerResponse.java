package com.gui.backend_enem.catalog.dto;

public record AnswerResponse(String correctAlternative, boolean annulled, String annulmentReason) {}
