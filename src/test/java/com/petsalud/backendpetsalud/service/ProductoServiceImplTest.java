package com.petsalud.backendpetsalud.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.repository.ProductoRepository;


 // Gestión de productos: inventario (stock y alerta de reabastecimiento) y categorías.

@ExtendWith(MockitoExtension.class)
class ProductoServiceImplTest {

    @Mock private ProductoRepository productoRepository;

    @InjectMocks private ProductoServiceImpl productoService;

    @Test
    @DisplayName("Un producto nuevo se guarda en el inventario")
    void agregarProducto_nuevo_seGuarda() {
        // Arrange
        Producto alimento = producto(null, "Alimento gato 3 kg", "Alimentos", 20);
        when(productoRepository.findByNombre("Alimento gato 3 kg")).thenReturn(Optional.empty());
        when(productoRepository.save(alimento)).thenReturn(alimento);

        // Act
        Producto guardado = productoService.agregarProducto(alimento);

        // Assert
        assertSame(alimento, guardado);
        verify(productoRepository).save(alimento);
    }

    @Test
    @DisplayName("No se puede agregar dos veces un producto con el mismo nombre")
    void agregarProducto_nombreRepetido_seRechaza() {
        // Arrange
        Producto existente = producto(1L, "Antipulgas", "Medicamentos", 10);
        when(productoRepository.findByNombre("Antipulgas")).thenReturn(Optional.of(existente));

        // Act
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> productoService.agregarProducto(producto(null, "Antipulgas", "Medicamentos", 5)));

        // Assert
        assertEquals("El producto ya existe", error.getMessage());
        verify(productoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Control de inventario: actualizar cambia nombre, precio, stock y categoría")
    void actualizarProducto_existente_actualizaLosDatos() {
        // Arrange
        Producto actual = producto(1L, "Collar", "Accesorios", 3);
        Producto cambios = producto(null, "Collar reflectante", "Accesorios", 25);
        cambios.setPrecio(new BigDecimal("8990"));
        when(productoRepository.findById(1L)).thenReturn(Optional.of(actual));
        when(productoRepository.save(actual)).thenReturn(actual);

        // Act
        Producto actualizado = productoService.actualizarProducto(1L, cambios);

        // Assert
        assertEquals("Collar reflectante", actualizado.getNombre());
        assertEquals(25, actualizado.getStock());
        assertEquals(new BigDecimal("8990"), actualizado.getPrecio());
        assertEquals("Accesorios", actualizado.getCategoria());
    }

    @Test
    @DisplayName("Actualizar un producto que no existe lanza error y no guarda nada")
    void actualizarProducto_inexistente_lanzaError() {
        // Arrange
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        // Act
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> productoService.actualizarProducto(99L, producto(null, "Collar", "Accesorios", 1)));

        // Assert
        assertEquals("Producto no encontrado", error.getMessage());
        verify(productoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Categorías - lista solo los productos de la categoría pedida")
    void listarPorCategoria_devuelveLosDeEsaCategoria() {
        // Arrange
        Producto antipulgas = producto(1L, "Antipulgas", "Medicamentos", 10);
        Producto antibiotico = producto(2L, "Antibiótico", "Medicamentos", 4);
        when(productoRepository.findByCategoria("Medicamentos")).thenReturn(List.of(antipulgas, antibiotico));

        // Act
        List<Producto> medicamentos = productoService.listarProductosPorCategoria("Medicamentos");

        // Assert
        assertEquals(2, medicamentos.size());
        assertTrue(medicamentos.stream().allMatch(p -> "Medicamentos".equals(p.getCategoria())));
    }

    @Test
    @DisplayName("Alerta de reabastecimiento - lista los productos con stock bajo el umbral")
    void listarStockBajo_devuelveLosQueHayQueReponer() {
        // Arrange
        Producto pocoStock = producto(2L, "Antibiótico", "Medicamentos", 4);
        when(productoRepository.findByStockLessThan(5)).thenReturn(List.of(pocoStock));

        // Act
        List<Producto> paraReponer = productoService.listarProductosConStockBajo(5);

        // Assert
        assertEquals(List.of(pocoStock), paraReponer);
        verify(productoRepository).findByStockLessThan(5);
    }

    @Test
    @DisplayName("Buscar, listar y eliminar productos se delega al repositorio")
    void consultasYEliminar_delegaEnElRepositorio() {
        // Arrange
        Producto collar = producto(1L, "Collar", "Accesorios", 3);
        when(productoRepository.findById(1L)).thenReturn(Optional.of(collar));
        when(productoRepository.findAll()).thenReturn(List.of(collar));

        // Act
        Optional<Producto> encontrado = productoService.obtenerProductoPorId(1L);
        List<Producto> todos = productoService.listarProductos();
        productoService.eliminarProducto(1L);

        // Assert
        assertEquals(Optional.of(collar), encontrado);
        assertEquals(List.of(collar), todos);
        verify(productoRepository).deleteById(1L);
    }

    // Datos de prueba 

    private static Producto producto(Long id, String nombre, String categoria, Integer stock) {
        return Producto.builder()
                .id(id).nombre(nombre).categoria(categoria).stock(stock)
                .precio(new BigDecimal("5990"))
                .build();
    }
}
