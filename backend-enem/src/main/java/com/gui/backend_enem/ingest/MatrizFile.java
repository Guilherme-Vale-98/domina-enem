package com.gui.backend_enem.ingest;

import java.util.List;

public record MatrizFile(List<MatrizArea> areas) {

  public record MatrizArea(String value, String label, List<MatrizCompetencia> competencias) {}

  public record MatrizCompetencia(int number, String description, List<MatrizHabilidade> habilidades) {}

  public record MatrizHabilidade(int number, String description) {}
}
