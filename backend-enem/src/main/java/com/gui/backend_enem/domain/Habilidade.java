package com.gui.backend_enem.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "habilidade")
public class Habilidade {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "area_id")
  private Area area;

  @ManyToOne(optional = false)
  @JoinColumn(name = "competencia_id")
  private Competencia competencia;

  @Column(nullable = false)
  private short number;

  @Column(nullable = false, columnDefinition = "text")
  private String description;

  protected Habilidade() {}

  public Habilidade(Area area, Competencia competencia, short number, String description) {
    this.area = area;
    this.competencia = competencia;
    this.number = number;
    this.description = description;
  }

  public Long getId() { return id; }
  public Area getArea() { return area; }
  public void setArea(Area area) { this.area = area; }
  public Competencia getCompetencia() { return competencia; }
  public void setCompetencia(Competencia competencia) { this.competencia = competencia; }
  public short getNumber() { return number; }
  public void setNumber(short number) { this.number = number; }
  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }
}
