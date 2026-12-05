package com.example.KonticketApi.controller;

import com.example.KonticketApi.dto.ResumenCompraDTO;
import com.example.KonticketApi.dto.ZonaVentaDTO;
import com.example.KonticketApi.dto.request.CotizacionRequestDTO;
import com.example.KonticketApi.dto.response.CompraResponseDTO;
import com.example.KonticketApi.model.Compra;
import com.example.KonticketApi.model.Evento;
import com.example.KonticketApi.repository.EventoRepository;
import com.example.KonticketApi.service.CompraService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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