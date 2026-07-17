package com.gui.backend_enem.ingest;

import java.util.List;

public record OverlayFile(String source, List<OverlayQuestion> questions) {}
