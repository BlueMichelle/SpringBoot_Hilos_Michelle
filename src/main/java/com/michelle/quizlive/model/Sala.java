package com.michelle.quizlive.model;


import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "salas")

public class Sala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 8)
    private String pin;

    @ManyToOne(optional = false)
    private Anfitrion anfitrion;

    @ManyToOne(optional = false)
    private Coleccion coleccion;

    @Column(nullable = false)
    private int cantidadPreguntas;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModoSeleccion modoSeleccion;

    @Column(nullable = false)
    private int tiempoPorPregunta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModoAvance modoAvance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoSala estado;

    @Column(nullable = false)
    private LocalDateTime creadaEn;

    @Column(nullable = false)
    private LocalDateTime ultimaActividad;

    private Integer indicePreguntaActual;
    private LocalDateTime preguntaIniciadaEn;

    @Enumerated(EnumType.STRING)
    private FaseSala fase;

    private LocalDateTime faseIniciadaEn;
    private LocalDateTime iniciadaEn;
    private LocalDateTime finalizadaEn;

    @PrePersist
    public void onCreate() {
        LocalDateTime ahora = LocalDateTime.now();
        this.creadaEn = ahora;
        this.ultimaActividad = ahora;
    }

    @PreUpdate
    public void onUpdate() {
        this.ultimaActividad = LocalDateTime.now();
    }

		// Getters y Setters
		public Long getId() {
			return id;
		}
	
		public String getPin() {
			return pin;
		}
	
		public void setPin(String pin) {
			this.pin = pin;
		}
	
		public Anfitrion getAnfitrion() {
			return anfitrion;
		}
	
		public void setAnfitrion(Anfitrion anfitrion) {
			this.anfitrion = anfitrion;
		}
	
		public Coleccion getColeccion() {
			return coleccion;
		}
	
		public void setColeccion(Coleccion coleccion) {
			this.coleccion = coleccion;
		}
	
		public int getCantidadPreguntas() {
			return cantidadPreguntas;
		}
	
		public void setCantidadPreguntas(int cantidadPreguntas) {
			this.cantidadPreguntas = cantidadPreguntas;
		}
	
		public ModoSeleccion getModoSeleccion() {
			return modoSeleccion;
		}
	
		public void setModoSeleccion(ModoSeleccion modoSeleccion) {
			this.modoSeleccion = modoSeleccion;
		}
	
		public int getTiempoPorPregunta() {
			return tiempoPorPregunta;
		}
	
		public void setTiempoPorPregunta(int tiempoPorPregunta) {
			this.tiempoPorPregunta = tiempoPorPregunta;
		}
	
		public ModoAvance getModoAvance() {
			return modoAvance;
		}
	
		public void setModoAvance(ModoAvance modoAvance) {
			this.modoAvance = modoAvance;
		}
	
		public EstadoSala getEstado() {
			return estado;
		}

		public void setEstado(EstadoSala estado) {
			this.estado = estado;
		}

		public LocalDateTime getCreadaEn() {
			return creadaEn;
		}

		public void setCreadaEn(LocalDateTime creadaEn) {
			this.creadaEn = creadaEn;
		}

		public LocalDateTime getUltimaActividad() {
			return ultimaActividad;
		}

		public void setUltimaActividad(LocalDateTime ultimaActividad) {
			this.ultimaActividad = ultimaActividad;
		}

		public Integer getIndicePreguntaActual() {
			return indicePreguntaActual;
		}

		public void setIndicePreguntaActual(Integer indicePreguntaActual) {
			this.indicePreguntaActual = indicePreguntaActual;
		}

		public LocalDateTime getPreguntaIniciadaEn() {
			return preguntaIniciadaEn;
		}

		public void setPreguntaIniciadaEn(LocalDateTime preguntaIniciadaEn) {
			this.preguntaIniciadaEn = preguntaIniciadaEn;
		}

		public FaseSala getFase() {
			return fase;
		}

		public void setFase(FaseSala fase) {
			this.fase = fase;
		}

		public LocalDateTime getFaseIniciadaEn() {
			return faseIniciadaEn;
		}

		public void setFaseIniciadaEn(LocalDateTime faseIniciadaEn) {
			this.faseIniciadaEn = faseIniciadaEn;
		}

		public LocalDateTime getIniciadaEn() {
			return iniciadaEn;
		}

		public void setIniciadaEn(LocalDateTime iniciadaEn) {
			this.iniciadaEn = iniciadaEn;
		}

		public LocalDateTime getFinalizadaEn() {
			return finalizadaEn;
		}

		public void setFinalizadaEn(LocalDateTime finalizadaEn) {
			this.finalizadaEn = finalizadaEn;
		}
	}