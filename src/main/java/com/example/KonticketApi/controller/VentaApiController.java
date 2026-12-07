package com.example.KonticketApi.controller;

import com.example.KonticketApi.dto.ResumenCompraDTO;
import com.example.KonticketApi.dto.ZonaVentaDTO;
import com.example.KonticketApi.dto.request.CotizacionRequestDTO;
import com.example.KonticketApi.dto.response.CompraResponseDTO;
import com.example.KonticketApi.exception.ResourceNotFoundException;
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

import java.util.LinkedHashMap;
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
    public ResponseEntity obtenerOpcionesVenta(@PathVariable Long id) {
        Evento evento = eventoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("El evento solicitado no existe"));

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("usaMapa", compraService.usaMapa(evento));
        resp.put("maximoPorCompra", CompraService.MAXIMO_POR_COMPRA);
        resp.put("opciones", compraService.opcionesDeVenta(evento));
        return ResponseEntity.ok(resp);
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
    public ResponseEntity<List> obtenerHistorialCompras(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<Compra> compras = compraService.obtenerHistorialPorCorreo(userDetails.getUsername());

        List historial = compras.stream()
                .map(compra -> {
                    Map<String, Object> item = compraService.datosConfirmacion(compra.getId(), userDetails.getUsername());
                    item.put("id", compra.getId());
                    item.put("folio", compra.getCodigoPedido());

                    boolean pasado = false;
                    if (compra.getBoletos() != null && !compra.getBoletos().isEmpty()
                            && compra.getBoletos().get(0).getEvento() != null
                            && compra.getBoletos().get(0).getEvento().getFechaHoraEvento() != null) {
                        pasado = compra.getBoletos().get(0).getEvento().getFechaHoraEvento()
                                .isBefore(java.time.LocalDateTime.now());
                    }
                    item.put("eventoPasado", pasado);
                    return item;
                })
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