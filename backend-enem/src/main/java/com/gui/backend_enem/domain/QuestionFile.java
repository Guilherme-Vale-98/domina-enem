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
@Table(name = "question_file")
public class QuestionFile {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "question_id")
  private Question question;

  @Column(columnDefinition = "text", nullable = false)
  private String url;

  @Column(nullable = false)
  private short position;

  public Long getId() { return id; }
  public Question getQuestion() { return question; }
  public void setQuestion(Question question) { this.question = question; }
  public String getUrl() { return url; }
  public void setUrl(String url) { this.url = url; }
  public short getPosition() { return position; }
  public void setPosition(short position) { this.position = position; }
}
