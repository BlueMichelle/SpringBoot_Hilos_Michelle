package com.michelle.quizlive.service;

import com.michelle.quizlive.model.Anfitrion;
import com.michelle.quizlive.model.Coleccion;
import com.michelle.quizlive.repository.ColeccionRepository;
import com.michelle.quizlive.repository.SalaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ColeccionService {

    private final ColeccionRepository coleccionRepository;
    private final SalaRepository salaRepository;

    public ColeccionService(ColeccionRepository coleccionRepository, SalaRepository salaRepository) {
        this.coleccionRepository = coleccionRepository;
        this.salaRepository = salaRepository;
    }

    public Coleccion crearColeccion(String nombre, String descripcion, Anfitrion propietario) {
        if (propietario == null) {
            throw new RuntimeException("Propietario obligatorio");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new RuntimeException("El nombre de la colección es obligatorio");
        }

        Coleccion c = new Coleccion();
        c.setNombre(nombre.trim());
        c.setDescripcion(descripcion == null ? null : descripcion.trim());
        c.setPropietario(propietario);

        return coleccionRepository.save(c);
    }

    public List<Coleccion> obtenerColeccionesPorAnfitrion(Anfitrion anfitrion) {
        return coleccionRepository.findByPropietario(anfitrion);
    }

    public Coleccion obtenerMiColeccionPorId(Anfitrion propietario, Long coleccionId) {
        Coleccion c = coleccionRepository.findById(coleccionId)
                .orElseThrow(() -> new RuntimeException("Colección no encontrada"));

        if (!c.getPropietario().getId().equals(propietario.getId())) {
            throw new RuntimeException("No tienes permiso para acceder a esta colección");
        }
        return c;
    }

    public Coleccion actualizarColeccion(Anfitrion propietario, Long coleccionId, String nombre, String descripcion) {
        if (nombre == null || nombre.isBlank()) {
            throw new RuntimeException("El nombre de la colección es obligatorio");
        }

        Coleccion c = obtenerMiColeccionPorId(propietario, coleccionId);
        c.setNombre(nombre.trim());
        c.setDescripcion(descripcion == null ? null : descripcion.trim());

        return coleccionRepository.save(c);
    }

    public void eliminarColeccion(Anfitrion propietario, Long coleccionId) {
        Coleccion c = obtenerMiColeccionPorId(propietario, coleccionId);
        long salas = salaRepository.countByColeccion(c);
        if (salas > 0) {
            throw new RuntimeException("No puedes borrar la colección mientras existan salas asociadas");
        }
        coleccionRepository.delete(c);
    }

    public boolean puedeUsarseEnSala(Coleccion coleccion) {
        return coleccion.getPreguntas() != null && coleccion.getPreguntas().size() >= 20;
    }
}