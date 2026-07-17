package com.gui.backend_enem.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "question")
public class Question {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "public_id", nullable = false, unique = true)
  private UUID publicId;

  @Column(nullable = false)
  private short year;

  @Column(name = "question_index", nullable = false)
  private short questionIndex;

  @Column(nullable = false)
  private String title;

  @ManyToOne
  @JoinColumn(name = "area_id")
  private Area area;

  @ManyToOne
  @JoinColumn(name = "language_id")
  private Language language;

  @ManyToOne
  @JoinColumn(name = "habilidade_id")
  private Habilidade habilidade;

  @Column(columnDefinition = "text")
  private String context;

  @Column(name = "alternatives_introduction", columnDefinition = "text")
  private String alternativesIntroduction;

  @Column(name = "correct_alternative", length = 1)
  private String correctAlternative;

  @Column(name = "annulled", nullable = false)
  private boolean annulled;

  @Column(name = "annulment_reason", columnDefinition = "text")
  private String annulmentReason;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("letter")
  private List<Alternative> alternatives = new ArrayList<>();

  @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("position")
  private List<QuestionFile> files = new ArrayList<>();

  public void addAlternative(Alternative a) { a.setQuestion(this); alternatives.add(a); }
  public void addFile(QuestionFile f) { f.setQuestion(this); files.add(f); }
  public void clearAlternatives() { alternatives.clear(); }
  public void clearFiles() { files.clear(); }

  public Long getId() { return id; }
  public UUID getPublicId() { return publicId; }
  public void setPublicId(UUID publicId) { this.publicId = publicId; }
  public short getYear() { return year; }
  public void setYear(short year) { this.year = year; }
  public short getQuestionIndex() { return questionIndex; }
  public void setQuestionIndex(short questionIndex) { this.questionIndex = questionIndex; }
  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }
  public Area getArea() { return area; }
  public void setArea(Area area) { this.area = area; }
  public Language getLanguage() { return language; }
  public void setLanguage(Language language) { this.language = language; }
  public Habilidade getHabilidade() { return habilidade; }
  public void setHabilidade(Habilidade habilidade) { this.habilidade = habilidade; }
  public String getContext() { return context; }
  public void setContext(String context) { this.context = context; }
  public String getAlternativesIntroduction() { return alternativesIntroduction; }
  public void setAlternativesIntroduction(String v) { this.alternativesIntroduction = v; }
  public String getCorrectAlternative() { return correctAlternative; }
  public void setCorrectAlternative(String v) { this.correctAlternative = v; }
  public boolean isAnnulled() { return annulled; }
  public void setAnnulled(boolean annulled) { this.annulled = annulled; }
  public String getAnnulmentReason() { return annulmentReason; }
  public void setAnnulmentReason(String annulmentReason) { this.annulmentReason = annulmentReason; }
  public Instant getCreatedAt() { return createdAt; }
  public void setCreatedAt(Instant v) { this.createdAt = v; }
  public Instant getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(Instant v) { this.updatedAt = v; }
  public List<Alternative> getAlternatives() { return alternatives; }
  public List<QuestionFile> getFiles() { return files; }
}
