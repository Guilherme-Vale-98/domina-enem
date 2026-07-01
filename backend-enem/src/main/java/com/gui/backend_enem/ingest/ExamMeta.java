package com.gui.backend_enem.ingest;

import java.util.List;

public record ExamMeta(String title, List<LabelValue> disciplines, List<LabelValue> languages) {}
