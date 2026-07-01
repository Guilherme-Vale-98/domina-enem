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
@Table(name = "alternative")
public class Alternative {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "question_id")
  private Question question;

  @Column(nullable = false, length = 1)
  private String letter;

  @Column(columnDefinition = "text")
  private String text;

  @Column(columnDefinition = "text")
  private String file;

  @Column(name = "is_correct", nullable = false)
  private boolean correct;

  public Long getId() { return id; }
  public Question getQuestion() { return question; }
  public void setQuestion(Question question) { this.question = question; }
  public String getLetter() { return letter; }
  public void setLetter(String letter) { this.letter = letter; }
  public String getText() { return text; }
  public void setText(String text) { this.text = text; }
  public String getFile() { return file; }
  public void setFile(String file) { this.file = file; }
  public boolean isCorrect() { return correct; }
  public void setCorrect(boolean correct) { this.correct = correct; }
}
