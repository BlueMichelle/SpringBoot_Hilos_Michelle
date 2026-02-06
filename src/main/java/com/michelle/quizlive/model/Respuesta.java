package com.michelle.quizlive.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "respuestas", uniqueConstraints = @UniqueConstraint(columnNames = { "jugador_id", "sala_pregunta_id" }))
public class Respuesta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	private Jugador jugador;

	@ManyToOne(optional = false)
	private SalaPregunta salaPregunta;

	@Column(nullable = false)
	private String opcionElegida;

	@Column(nullable = false)
	private boolean correcta;

	@Column(nullable = false)
	private LocalDateTime respondidaEn;

	@PrePersist
	public void onCreate() {
		this.respondidaEn = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public Jugador getJugador() {
		return jugador;
	}

	public void setJugador(Jugador jugador) {
		this.jugador = jugador;
	}

	public SalaPregunta getSalaPregunta() {
		return salaPregunta;
	}

	public void setSalaPregunta(SalaPregunta salaPregunta) {
		this.salaPregunta = salaPregunta;
	}

	public String getOpcionElegida() {
		return opcionElegida;
	}

	public void setOpcionElegida(String opcionElegida) {
		this.opcionElegida = opcionElegida;
	}

	public boolean isCorrecta() {
		return correcta;
	}

	public void setCorrecta(boolean correcta) {
		this.correcta = correcta;
	}

	public LocalDateTime getRespondidaEn() {
		return respondidaEn;
	}

	public void setRespondidaEn(LocalDateTime respondidaEn) {
		this.respondidaEn = respondidaEn;
	}
}