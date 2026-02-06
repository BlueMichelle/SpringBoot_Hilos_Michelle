package com.michelle.quizlive.service;

import com.michelle.quizlive.model.Coleccion;
import com.michelle.quizlive.model.Pregunta;
import com.michelle.quizlive.repository.PreguntaRepository;
import org.springframework.stereotype.Service;

@Service
public class PreguntaService {

    private final PreguntaRepository preguntaRepository;

    public PreguntaService(PreguntaRepository preguntaRepository) {
        this.preguntaRepository = preguntaRepository;
    }

    public Pregunta crear(Coleccion coleccion, String enunciado,
                          String opcionA, String opcionB, String opcionC, String opcionD,
                          String opcionCorrecta) {
        validar(enunciado, opcionA, opcionB, opcionC, opcionD, opcionCorrecta);

        Pregunta p = new Pregunta();
        p.setColeccion(coleccion);
        p.setEnunciado(enunciado.trim());
        p.setOpcionA(opcionA.trim());
        p.setOpcionB(opcionB.trim());
        p.setOpcionC(opcionC.trim());
        p.setOpcionD(opcionD.trim());
        p.setOpcionCorrecta(opcionCorrecta.trim().toUpperCase());

        return preguntaRepository.save(p);
    }

    public Pregunta actualizar(Pregunta p, String enunciado,
                               String opcionA, String opcionB, String opcionC, String opcionD,
                               String opcionCorrecta) {
        validar(enunciado, opcionA, opcionB, opcionC, opcionD, opcionCorrecta);

        p.setEnunciado(enunciado.trim());
        p.setOpcionA(opcionA.trim());
        p.setOpcionB(opcionB.trim());
        p.setOpcionC(opcionC.trim());
        p.setOpcionD(opcionD.trim());
        p.setOpcionCorrecta(opcionCorrecta.trim().toUpperCase());

        return preguntaRepository.save(p);
    }

    public void eliminar(Pregunta p) {
        preguntaRepository.delete(p);
    }

    public void generarPreguntasDemo(Coleccion coleccion, int cantidad) {
        for (int i = 1; i <= cantidad; i++) {
            String enunciado = "Pregunta demo " + i + " (coleccion " + coleccion.getId() + ")";
            crear(coleccion, enunciado, "Opcion A", "Opcion B", "Opcion C", "Opcion D", "A");
        }
    }

    private void validar(String enunciado, String a, String b, String c, String d, String correcta) {
        if (enunciado == null || enunciado.isBlank()) 
            throw new RuntimeException("El enunciado es obligatorio");
        if (a == null || a.isBlank() || b == null || b.isBlank() || 
            c == null || c.isBlank() || d == null || d.isBlank())
            throw new RuntimeException("Las 4 opciones deben estar rellenas");

        String opt = correcta == null ? "" : correcta.trim().toUpperCase();
        if (!(opt.equals("A") || opt.equals("B") || opt.equals("C") || opt.equals("D")))
            throw new RuntimeException("La correcta debe ser A, B, C o D");
    }
}
