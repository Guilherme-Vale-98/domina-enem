package com.gui.backend_enem.ingest;

public record TagResult(
    int year, String area, String prova, int matched, int total, int tagged, boolean ok) {}
