package com.example.KonticketApi.controller;

import com.example.KonticketApi.dto.ResumenCompraDTO;
import com.example.KonticketApi.dto.ZonaVentaDTO;
import com.example.KonticketApi.dto.request.CotizacionRequestDTO;
import com.example.KonticketApi.dto.response.CompraResponseDTO;
import com.example.KonticketApi.model.Compra;
import com.example.KonticketApi.model.Evento;
import com.example.KonticketApi.repository.CompraRepository;
import com.example.KonticketApi.repository.EventoRepository;
import com.example.KonticketApi.service.CompraService;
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
    private final CompraRepository compraRepository;

    public VentaApiController(CompraService compraService,
                              EventoRepository eventoRepository,
                              CompraRepository compraRepository) {
        this.compraService = compraService;
        this.eventoRepository = eventoRepository;
        this.compraRepository = compraRepository;
    }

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

    @PostMapping("/compras")
    public ResponseEntity crearCompra(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {

        Long eventoId = Long.valueOf(String.valueOf(body.get("eventoId")));
        Long tipoId = Long.valueOf(String.valueOf(body.get("tipoId")));
        Integer cantidad = body.get("cantidad") != null ? Integer.valueOf(String.valueOf(body.get("cantidad"))) : 1;

        Object rawAsientos = body.get("asientos");
        String asientos = null;
        if (rawAsientos instanceof List<?> lista) {
            asientos = String.join(",", lista.stream().map(String::valueOf).toList());
        } else if (rawAsientos != null) {
            asientos = String.valueOf(rawAsientos);
        }

        String nombreCompleto = String.valueOf(body.getOrDefault("nombreCompleto", ""));
        String email = String.valueOf(body.getOrDefault("email", userDetails.getUsername()));
        String telefono = String.valueOf(body.getOrDefault("telefono", ""));
        String metodoPago = String.valueOf(body.getOrDefault("metodoPago", "Tarjeta de Crédito / Débito"));

        Compra compra = compraService.registrarCompra(
                eventoId,
                tipoId,
                asientos,
                cantidad,
                nombreCompleto,
                email,
                telefono,
                metodoPago
        );

        Map<String, Object> confirmacion = compraService.datosConfirmacion(compra.getId(), email);
        confirmacion.put("id", compra.getId());
        confirmacion.put("folio", compra.getCodigoPedido());

        return ResponseEntity.status(HttpStatus.CREATED).body(confirmacion);
    }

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

    @GetMapping("/compras/{folio}")
    public ResponseEntity obtenerCompraPorFolio(
            @PathVariable String folio,
            @AuthenticationPrincipal UserDetails userDetails) {

        Compra compra = compraRepository.findByCodigoPedido(folio)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la compra con folio " + folio));

        Map<String, Object> confirmacion = compraService.datosConfirmacion(compra.getId(), userDetails.getUsername());
        confirmacion.put("id", compra.getId());
        confirmacion.put("folio", compra.getCodigoPedido());
        return ResponseEntity.ok(confirmacion);
    }
}