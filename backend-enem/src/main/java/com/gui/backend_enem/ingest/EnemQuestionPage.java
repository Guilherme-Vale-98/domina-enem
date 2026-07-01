package com.gui.backend_enem.ingest;

import java.util.List;

public record EnemQuestionPage(EnemPageMetadata metadata, List<EnemQuestion> questions) {}
