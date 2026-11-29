package com.petsalud.backendpetsalud.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// Ciclo de vida de una cita - AGENDADA puede pasar a COMPLETADA o CANCELADA, y esos dos son estados finales
class EstadoCitaTest {

    @Test
    @DisplayName("Una cita AGENDADA puede pasar a COMPLETADA o a CANCELADA")
    void agendada_puedeCompletarseOCancelarse() {
        // Arrange
        EstadoCita agendada = EstadoCita.AGENDADA;

        // Act + Assert
        assertTrue(agendada.puedeCambiarA(EstadoCita.COMPLETADA));
        assertTrue(agendada.puedeCambiarA(EstadoCita.CANCELADA));
    }

    @Test
    @DisplayName("Una cita COMPLETADA ya no puede cambiar de estado")
    void completada_esEstadoFinal() {
        // Arrange
        EstadoCita completada = EstadoCita.COMPLETADA;

        // Act + Assert
        assertFalse(completada.puedeCambiarA(EstadoCita.AGENDADA));
        assertFalse(completada.puedeCambiarA(EstadoCita.CANCELADA));
    }

    @Test
    @DisplayName("Una cita CANCELADA ya no puede cambiar de estado")
    void cancelada_esEstadoFinal() {
        // Arrange
        EstadoCita cancelada = EstadoCita.CANCELADA;

        // Act + Assert
        assertFalse(cancelada.puedeCambiarA(EstadoCita.AGENDADA));
        assertFalse(cancelada.puedeCambiarA(EstadoCita.COMPLETADA));
    }
}