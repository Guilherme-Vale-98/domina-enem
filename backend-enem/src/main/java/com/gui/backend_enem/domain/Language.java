package com.gui.backend_enem.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "language")
public class Language {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  private String value;

  @Column(nullable = false)
  private String label;

  protected Language() {}

  public Language(String value, String label) {
    this.value = value;
    this.label = label;
  }

  public Long getId() { return id; }
  public String getValue() { return value; }
  public void setValue(String value) { this.value = value; }
  public String getLabel() { return label; }
  public void setLabel(String label) { this.label = label; }
}
