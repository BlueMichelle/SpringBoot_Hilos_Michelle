package com.michelle.quizlive.model;


import jakarta.persistence.*;

@Entity
@Table(name = "preguntas")
public class Pregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String enunciado;

    @Column(nullable = false)
    private String opcionA;

    @Column(nullable = false)
    private String opcionB;

    @Column(nullable = false)
    private String opcionC;

    @Column(nullable = false)
    private String opcionD;

    @Column(nullable = false)
    private String opcionCorrecta;

    @ManyToOne(optional = false)
    private Coleccion coleccion;

    public Long getId() {
    	return id; 
    	}
    
    public String getEnunciado() { 
    	return enunciado; 
    	}
    public void setEnunciado(String enunciado) { 
    	this.enunciado = enunciado; 
    	}
    public String getOpcionA() { 
    	return opcionA; 
    	}
    public void setOpcionA(String opcionA) { 
    	this.opcionA = opcionA; 
    	}
    public String getOpcionB() { 
    	return opcionB; 
    	}
    public void setOpcionB(String opcionB) { 
    	this.opcionB = opcionB; 
    	}
    public String getOpcionC() { 
    	return opcionC; 
    	}
    public void setOpcionC(String opcionC) { 
    	this.opcionC = opcionC; 
    	}
    public String getOpcionD() { 
    	return opcionD; 
    	}
    public void setOpcionD(String opcionD) { 
    	this.opcionD = opcionD; 
    	}
    public String getOpcionCorrecta() { 
    	return opcionCorrecta; 
    	}
    public void setOpcionCorrecta(String opcionCorrecta) { 
    	this.opcionCorrecta = opcionCorrecta; 
    	}
    public Coleccion getColeccion() { 
    	return coleccion; 
    	}
    public void setColeccion(Coleccion coleccion) { 
    	this.coleccion = coleccion; 
    	}
    
    
}