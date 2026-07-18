package com.gui.backend_enem.catalog.dto;

import java.util.List;

public record LookupArea(String value, String label, List<LookupCompetencia> competencias) {}
