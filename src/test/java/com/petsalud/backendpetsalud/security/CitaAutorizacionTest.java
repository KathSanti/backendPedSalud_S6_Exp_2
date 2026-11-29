package com.petsalud.backendpetsalud.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.EstadoCita;
import com.petsalud.backendpetsalud.monitoreo.SuspiciousActivityService;
import com.petsalud.backendpetsalud.service.CitaService;

// Permisos de las citas - el cliente agenda solo para sus mascotas y solo el veterinario cambia el estado
@WebMvcTest(controllers = CitaController.class)
@Import({SecurityConfig.class, SuspiciousActivityService.class})
class CitaAutorizacionTest {

    @Autowired private MockMvc mockMvc;

    @MockBean private CitaService citaService;
    @MockBean private JwtService jwtService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;
    @MockBean(name = "accesoRecursos") private AccesoRecursos accesoRecursos;

    @Test
    @DisplayName("Sin token no se puede agendar una cita (401)")
    void agendar_sinToken_401() throws Exception {
        // Arrange: no hay usuario autenticado

        // Act + Assert
        mockMvc.perform(agendarPara(10L)).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    @DisplayName("Un CLIENTE agenda una cita para su propia mascota (200)")
    void agendar_clienteConSuMascota_200() throws Exception {
        // Arrange
        when(accesoRecursos.mascota(any(), eq(10L))).thenReturn(true);
        when(citaService.agendarCita(eq(10L), eq(20L), any(), eq("Control"))).thenReturn(cita(EstadoCita.AGENDADA));

        // Act + Assert
        mockMvc.perform(agendarPara(10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("AGENDADA"));
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    @DisplayName("Un CLIENTE no puede agendar para la mascota de otra persona (403)")
    void agendar_clienteConMascotaAjena_403() throws Exception {
        // Arrange
        when(accesoRecursos.mascota(any(), eq(11L))).thenReturn(false);

        // Act + Assert
        mockMvc.perform(agendarPara(11L)).andExpect(status().isForbidden());
        verify(citaService, never()).agendarCita(any(), any(), any(), any());
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    @DisplayName("Un CLIENTE no puede cambiar el estado de una cita (403)")
    void cambiarEstado_cliente_403() throws Exception {
        // Arrange: @WithMockUser simula a un CLIENTE

        // Act + Assert
        mockMvc.perform(put("/api/citas/50/estado").param("estado", "COMPLETADA"))
                .andExpect(status().isForbidden());
        verify(citaService, never()).actualizarEstadoCita(any(), any());
    }

    @Test
    @WithMockUser(roles = "VETERINARIO")
    @DisplayName("El VETERINARIO marca la cita como COMPLETADA (200)")
    void cambiarEstado_veterinario_200() throws Exception {
        // Arrange
        when(citaService.actualizarEstadoCita(50L, EstadoCita.COMPLETADA)).thenReturn(cita(EstadoCita.COMPLETADA));

        // Act + Assert
        mockMvc.perform(put("/api/citas/50/estado").param("estado", "COMPLETADA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADA"));
    }

    // Datos de prueba

    private MockHttpServletRequestBuilder agendarPara(Long mascotaId) {
        return post("/api/citas")
                .param("mascotaId", mascotaId.toString())
                .param("veterinarioId", "20")
                .param("fechaHora", "2026-12-10T10:00:00")
                .param("motivo", "Control");
    }

    private Cita cita(EstadoCita estado) {
        return Cita.builder().id(50L).motivo("Control").estado(estado).build();
    }
}