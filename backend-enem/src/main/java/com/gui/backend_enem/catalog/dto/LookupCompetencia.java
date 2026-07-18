package com.gui.backend_enem.catalog.dto;

import java.util.List;

public record LookupCompetencia(int number, String description, List<HabilidadeRef> habilidades) {}
