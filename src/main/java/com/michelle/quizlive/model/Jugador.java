package com.michelle.quizlive.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "jugadores")
public class Jugador {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String nombre;

	@ManyToOne(optional = false)
	private Sala sala;

	@Column(nullable = false)
	private LocalDateTime unidoEn;

	@Column(nullable = false)
	private LocalDateTime ultimaVezVisto;

	@Column(nullable = false)
	private int puntuacion;

	@PrePersist
	public void onCreate() {
		LocalDateTime ahora = LocalDateTime.now();
		this.unidoEn = ahora;
		this.ultimaVezVisto = ahora;
	}

	public Long getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public Sala getSala() {
		return sala;
	}

	public void setSala(Sala sala) {
		this.sala = sala;
	}

	public LocalDateTime getUnidoEn() {
		return unidoEn;
	}

	public void setUnidoEn(LocalDateTime unidoEn) {
		this.unidoEn = unidoEn;
	}

	public LocalDateTime getUltimaVezVisto() {
		return ultimaVezVisto;
	}

	public void setUltimaVezVisto(LocalDateTime ultimaVezVisto) {
		this.ultimaVezVisto = ultimaVezVisto;
	}

	public int getPuntuacion() {
		return puntuacion;
	}

	public void setPuntuacion(int puntuacion) {
		this.puntuacion = puntuacion;
	}
}