package com.gui.backend_enem.ingest;

import java.util.List;

public record Snapshot(int year, String fetchedAt, ExamMeta exam, List<EnemQuestion> questions) {}
