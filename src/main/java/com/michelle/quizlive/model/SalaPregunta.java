package com.michelle.quizlive.model;

import jakarta.persistence.*;

@Entity
@Table(name = "sala_preguntas", uniqueConstraints = @UniqueConstraint(columnNames = { "sala_id", "pregunta_id" }))

public class SalaPregunta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	private Sala sala;

	@ManyToOne(optional = false)
	private Pregunta pregunta;

	@Column(nullable = false)
	private int orden;

	public Long getId() {
		return id;
	}

	public Sala getSala() {
		return sala;
	}

	public void setSala(Sala sala) {
		this.sala = sala;
	}

	public Pregunta getPregunta() {
		return pregunta;
	}

	public void setPregunta(Pregunta pregunta) {
		this.pregunta = pregunta;
	}

	public int getOrden() {
		return orden;
	}

	public void setOrden(int orden) {
		this.orden = orden;
	}
}