package com.gui.backend_enem.catalog.dto;

import java.util.List;

public record Lookups(List<Integer> years, List<LanguageRef> languages, List<LookupArea> areas) {}
