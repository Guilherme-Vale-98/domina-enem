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
@Table(name = "competencia")
public class Competencia {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "area_id")
  private Area area;

  @Column(nullable = false)
  private short number;

  @Column(nullable = false, columnDefinition = "text")
  private String description;

  protected Competencia() {}

  public Competencia(Area area, short number, String description) {
    this.area = area;
    this.number = number;
    this.description = description;
  }

  public Long getId() { return id; }
  public Area getArea() { return area; }
  public void setArea(Area area) { this.area = area; }
  public short getNumber() { return number; }
  public void setNumber(short number) { this.number = number; }
  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }
}
