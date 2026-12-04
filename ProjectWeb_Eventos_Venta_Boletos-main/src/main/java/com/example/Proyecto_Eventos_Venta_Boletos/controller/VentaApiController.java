package com.example.Proyecto_Eventos_Venta_Boletos.controller;

import com.example.Proyecto_Eventos_Venta_Boletos.dto.ResumenCompraDTO;
import com.example.Proyecto_Eventos_Venta_Boletos.dto.ZonaVentaDTO;
import com.example.Proyecto_Eventos_Venta_Boletos.dto.request.CotizacionRequestDTO;
import com.example.Proyecto_Eventos_Venta_Boletos.dto.request.ProcesarPagoDTO;
import com.example.Proyecto_Eventos_Venta_Boletos.dto.response.CompraResponseDTO;
import com.example.Proyecto_Eventos_Venta_Boletos.dto.response.ConfirmacionResponseDTO;
import com.example.Proyecto_Eventos_Venta_Boletos.model.Compra;
import com.example.Proyecto_Eventos_Venta_Boletos.model.Evento;
import com.example.Proyecto_Eventos_Venta_Boletos.repository.EventoRepository;
import com.example.Proyecto_Eventos_Venta_Boletos.service.CompraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class VentaApiController {

    private final CompraService compraService;
    private final EventoRepository eventoRepository;

    public VentaApiController(CompraService compraService, EventoRepository eventoRepository) {
        this.compraService = compraService;
        this.eventoRepository = eventoRepository;
    }

    // Opciones y disponibilidad de para la vista de venta
    @GetMapping("/eventos/{id}/opciones-venta")
    public ResponseEntity<List<ZonaVentaDTO>> obtenerOpcionesVenta(@PathVariable Long id) {
        Evento evento = eventoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("El evento solicitado no existe"));
        return ResponseEntity.ok(compraService.opcionesDeVenta(evento));
    }

    @PostMapping("/cotizaciones")
    public ResponseEntity<ResumenCompraDTO> cotizarCompra(@Valid @RequestBody CotizacionRequestDTO dto) {
        ResumenCompraDTO resumen = compraService.cotizar(
                dto.getEventoId(),
                dto.getTipoId(),
                dto.getAsientos(),
                dto.getCantidad()
        );
        return ResponseEntity.ok(resumen);
    }

    // Historial de compras del usuario autenticado (identidad extraída del JWT)
    @GetMapping("/compras")
    public ResponseEntity<List<CompraResponseDTO>> obtenerHistorialCompras(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<Compra> compras = compraService.obtenerHistorialPorCorreo(userDetails.getUsername());

        List<CompraResponseDTO> historial = compras.stream()
                .map(compra -> CompraResponseDTO.builder()
                        .id(compra.getId())
                        .codigoPedido(compra.getCodigoPedido())
                        .fechaHoraCompra(compra.getFechaHora())
                        .metodoPago(compra.getMetodoPago())
                        .montoTotal(compra.getMontoTotal())
                        .totalVendidos(compra.getTotalVendidos())
                        .asistenteId(compra.getAsistente() != null ? compra.getAsistente().getId() : null)
                        .asistenteNombre(compra.getAsistente() != null ? compra.getAsistente().getNombre() : null)
                        .asistenteCorreo(compra.getAsistente() != null ? compra.getAsistente().getCorreo() : null)
                        .build())
                .toList();

        return ResponseEntity.ok(historial);
    }
}