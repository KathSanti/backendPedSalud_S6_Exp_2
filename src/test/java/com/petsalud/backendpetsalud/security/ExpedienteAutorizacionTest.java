package com.petsalud.backendpetsalud.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.monitoreo.SuspiciousActivityService;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;

// Accesibilidad de los expedientes - solo el veterinario crea registros con su id del token
// el cliente solo ve los de sus mascotas
@WebMvcTest(controllers = ExpedienteMedicoController.class)
@Import({SecurityConfig.class, SuspiciousActivityService.class})
class ExpedienteAutorizacionTest {

    @Autowired private MockMvc mockMvc;

    @MockBean private ExpedienteMedicoService expedienteService;
    @MockBean private JwtService jwtService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;
    @MockBean(name = "accesoRecursos") private AccesoRecursos accesoRecursos;

    @Test
    @DisplayName("Sin token no se puede leer un expediente médico (401)")
    void verExpediente_sinToken_401() throws Exception {
        // Arrange no hay usuario autenticado

        // Act + Assert
        mockMvc.perform(get("/api/expedientes/7")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    @DisplayName("Un CLIENTE no puede crear registros médicos (403)")
    void crear_cliente_403() throws Exception {
        // Arrange @WithMockUser simula a un CLIENTE

        // Act + Assert
        mockMvc.perform(crearRegistro()).andExpect(status().isForbidden());
        verify(expedienteService, never()).agregarRegistro(any(), any(), any());
    }

    @Test
    @DisplayName("El VETERINARIO crea el registro y queda a su nombre: el id sale del token (200)")
    void crear_veterinario_usaElIdDelToken() throws Exception {
        // Arrange
        Usuario esteban = Usuario.builder().id(20L).email("esteban@petsalud.test")
                .password("clave").rol(Rol.VETERINARIO).build();
        when(expedienteService.agregarRegistro(eq(10L), eq(20L), any())).thenReturn(new ExpedienteMedico());

        // Act + Assert
        mockMvc.perform(crearRegistro().with(user(new UsuarioDetails(esteban))))
                .andExpect(status().isOk());
        verify(expedienteService).agregarRegistro(eq(10L), eq(20L), any());
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    @DisplayName("Un CLIENTE no ve el expediente de la mascota de otra persona (403)")
    void verExpediente_clienteAjeno_403() throws Exception {
        // Arrange
        when(accesoRecursos.expediente(any(), eq(8L))).thenReturn(false);

        // Act + Assert
        mockMvc.perform(get("/api/expedientes/8")).andExpect(status().isForbidden());
        verify(expedienteService, never()).obtenerRegistroPorId(any());
    }

    @Test
    @WithMockUser(roles = "VETERINARIO")
    @DisplayName("El VETERINARIO puede ver cualquier expediente (200)")
    void verExpediente_veterinario_200() throws Exception {
        // Arrange
        when(expedienteService.obtenerRegistroPorId(7L)).thenReturn(Optional.of(new ExpedienteMedico()));

        // Act + Assert
        mockMvc.perform(get("/api/expedientes/7")).andExpect(status().isOk());
    }

    // Datos de prueba

    private MockHttpServletRequestBuilder crearRegistro() {
        return post("/api/expedientes")
                .param("mascotaId", "10")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descripcion\":\"Se rasca la oreja\",\"diagnostico\":\"Otitis\",\"tratamiento\":\"Gotas\"}");
    }
}