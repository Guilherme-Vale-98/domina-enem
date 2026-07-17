package com.gui.backend_enem.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

  private String task = "none";
  private Integer year;
  private String snapshotDir = "data/snapshots";
  private String matrizFile = "data/matriz.json";
  private String microdadosDir = "data/microdados";
  private String overlayFile = "data/manual/enem-extra.json";
  private final Enem enem = new Enem();

  public String getTask() { return task; }
  public void setTask(String task) { this.task = task; }
  public Integer getYear() { return year; }
  public void setYear(Integer year) { this.year = year; }
  public String getSnapshotDir() { return snapshotDir; }
  public void setSnapshotDir(String snapshotDir) { this.snapshotDir = snapshotDir; }
  public String getMatrizFile() { return matrizFile; }
  public void setMatrizFile(String matrizFile) { this.matrizFile = matrizFile; }
  public String getMicrodadosDir() { return microdadosDir; }
  public void setMicrodadosDir(String microdadosDir) { this.microdadosDir = microdadosDir; }
  public String getOverlayFile() { return overlayFile; }
  public void setOverlayFile(String overlayFile) { this.overlayFile = overlayFile; }
  public Enem getEnem() { return enem; }

  public static class Enem {
    private String baseUrl = "https://api.enem.dev/v1";
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
  }
}
