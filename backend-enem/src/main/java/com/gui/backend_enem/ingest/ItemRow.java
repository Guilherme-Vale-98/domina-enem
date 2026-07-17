package com.gui.backend_enem.ingest;

public record ItemRow(
    int position,
    String area,
    long itemId,
    String gabarito,
    int habilidade,
    boolean abandoned,
    String motivo,
    boolean adapted,
    String cor,
    String prova,
    String lingua) {}
