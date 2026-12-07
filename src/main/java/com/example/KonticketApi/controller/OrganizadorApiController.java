package com.example.KonticketApi.controller;

import com.example.KonticketApi.EstadosENUM.EstadoEventoENUM;
import com.example.KonticketApi.dto.MetricasOrganizadorDTO;
import com.example.KonticketApi.model.Evento;
import com.example.KonticketApi.model.Organizador;
import com.example.KonticketApi.service.OrganizadorService;
import com.example.KonticketApi.util.MapaRecinto;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/organizador")
public class OrganizadorApiController {

    private final OrganizadorService organizadorService;

    public OrganizadorApiController(OrganizadorService organizadorService) {
        this.organizadorService = organizadorService;
    }

    private Organizador organizadorActual(UserDetails user) {
        return organizadorService.obtenerPorCorreo(user.getUsername());
    }

    // Panel y Métricas ---
    @GetMapping("/panel")
    public ResponseEntity obtenerPanel(
            @RequestParam(name = "eventoId", required = false) Long eventoSolicitado,
            @RequestParam(name = "dias", required = false, defaultValue = "30") int dias,
            @AuthenticationPrincipal UserDetails user) {

        Organizador org = organizadorActual(user);
        Long orgId = org.getId();
        List<Evento> eventos = organizadorService.obtenerEventosPorOrganizador(orgId);

        boolean esSuyo = eventoSolicitado != null && eventos.stream().anyMatch(e -> e.getId().equals(eventoSolicitado));
        Long eventoId = esSuyo ? eventoSolicitado : null;
        if (dias != 7 && dias != 30 && dias != 90) dias = 30;

        MetricasOrganizadorDTO metricas = organizadorService.calcularMetricas(orgId, eventoId);

        List listaEventos = eventos.stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("nombre", e.getNombre());
            m.put("fechaCorta", e.getFechaCorta());
            m.put("estadoEvento", e.getEstadoEvento() != null ? e.getEstadoEvento().name() : "PROGRAMADO");
            return m;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("organizador", Map.of("id", org.getId(), "nombre", org.getNombre(), "correo", org.getCorreo()));
        res.put("eventos", listaEventos);
        res.put("eventoSeleccionadoId", eventoId);
        res.put("diasSeleccionados", dias);
        res.put("metricas", metricas);
        res.put("inventario", organizadorService.obtenerInventario(orgId, eventoId));
        res.put("curva", organizadorService.curvaVentas(orgId, eventoId, dias));
        res.put("diasProximoEvento", organizadorService.diasParaProximoEvento(orgId, eventoId));
        res.put("tipoTop", organizadorService.tipoConMasIngresos(orgId, eventoId).orElse(null));

        return ResponseEntity.ok(res);
    }

    // Reporte CSV ---
    @GetMapping("/reporte.csv")
    public ResponseEntity<byte[]> reporteCsv(
            @RequestParam(name = "eventoId", required = false) Long eventoId,
            @AuthenticationPrincipal UserDetails user) {

        Long orgId = organizadorActual(user).getId();
        boolean esSuyo = eventoId == null || organizadorService.obtenerEventosPorOrganizador(orgId)
                .stream().anyMatch(e -> e.getId().equals(eventoId));
        byte[] csv = organizadorService.generarReporteCsv(orgId, esSuyo ? eventoId : null)
                .getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("reporte-konticket-" + LocalDate.now() + ".csv").build().toString())
                .body(csv);
    }

    // Perfil del Organizador ---
    @GetMapping("/perfil")
    public ResponseEntity verPerfil(@AuthenticationPrincipal UserDetails user) {
        Organizador org = organizadorActual(user);
        int totalEventos = organizadorService.obtenerEventosPorOrganizador(org.getId()).size();
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", org.getId());
        res.put("nombre", org.getNombre());
        res.put("correo", org.getCorreo());
        res.put("telefono", org.getTelefono());
        res.put("fechaNacimiento", org.getFechaNacimiento());
        res.put("totalEventos", totalEventos);
        return ResponseEntity.ok(res);
    }

    @PutMapping("/perfil")
    public ResponseEntity<?> actualizarPerfil(@RequestBody Map<String, Object> body,
                                              @AuthenticationPrincipal UserDetails user) {
        try {
            Organizador org = organizadorActual(user);
            Organizador datos = new Organizador();
            datos.setNombre((String) body.get("nombre"));
            datos.setCorreo((String) body.get("correo"));
            datos.setTelefono((String) body.get("telefono"));
            String fechaNac = (String) body.get("fechaNacimiento");
            if (fechaNac != null && !fechaNac.isBlank()) {
                datos.setFechaNacimiento(LocalDate.parse(fechaNac));
            }
            String nuevaPass = (String) body.get("contrasenia");
            if (nuevaPass != null && !nuevaPass.isBlank()) {
                datos.setContrasenia(nuevaPass);
            }

            Organizador actualizado = organizadorService.actualizarPerfil(org.getId(), datos);
            return ResponseEntity.ok(Map.of(
                    "mensaje", "Perfil actualizado correctamente.",
                    "correoCambiado", !org.getCorreo().equalsIgnoreCase(actualizado.getCorreo())
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Plantilla del Mapa y Datos para Crear/Editar Evento ---
    @GetMapping("/zonas-mapa")
    public ResponseEntity obtenerZonasMapa() {
        List zonas = new ArrayList<>();
        for (MapaRecinto.Zona z : MapaRecinto.ZONAS) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("codigo", z.codigo());
            m.put("nombre", z.nombre());
            m.put("descripcion", z.descripcion());
            m.put("color", z.color());
            m.put("numerada", z.isNumerada());
            m.put("asientos", z.getTotalAsientos());
            m.put("filas", z.isNumerada()
                    ? z.filas().size() + " filas × " + z.asientosPorFila() + " asientos"
                    : "De pie, sin asiento asignado");
            zonas.add(m);
        }
        return ResponseEntity.ok(Map.of(
                "nombrePlantilla", MapaRecinto.NOMBRE_PLANTILLA,
                "zonas", zonas
        ));
    }

    @GetMapping("/eventos/{id}")
    public ResponseEntity<?> obtenerEventoEditar(@PathVariable Long id, @AuthenticationPrincipal UserDetails user) {
        try {
            Evento ev = organizadorService.obtenerEventoParaEditar(id, organizadorActual(user).getId());
            List tipos = ev.getTiposBoleto().stream().map(t -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", t.getId());
                m.put("tipoNombre", t.getTipoNombre());
                m.put("precio", t.getPrecio());
                m.put("cantidad", t.getCantidad());
                m.put("cantidadVendida", t.getCantidadVendida());
                m.put("descripcion", t.getDescripcion());
                return m;
            }).toList();

            String lineup = ev.getArtistaEventos() == null ? "" : ev.getArtistaEventos().stream()
                    .filter(ae -> ae.getArtista() != null)
                    .map(ae -> ae.getArtista().getNombre())
                    .collect(Collectors.joining(", "));

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("id", ev.getId());
            res.put("nombre", ev.getNombre());
            res.put("descripcion", ev.getDescripcion());
            res.put("categoria", ev.getCategoria());
            res.put("lugar", ev.getLugar());
            res.put("fechaHoraEvento", ev.getFechaHoraEvento() != null ? ev.getFechaHoraEvento().toString() : "");
            res.put("capacidad", ev.getCapacidad());
            res.put("modalidadAsientos", ev.getModalidadAsientos() != null ? ev.getModalidadAsientos() : "GENERAL");
            res.put("estadoEvento", ev.getEstadoEvento() != null ? ev.getEstadoEvento().name() : "DISPONIBLE");
            res.put("lineup", lineup);
            res.put("conVentas", ev.isConVentas());
            res.put("tieneImagen", (ev.getImagenEventoUrl() != null && !ev.getImagenEventoUrl().isBlank()) || (ev.getImagenEvento() != null && ev.getImagenEvento().length > 0));
            res.put("tieneCroquis", (ev.getCroquisUrl() != null && !ev.getCroquisUrl().isBlank()) || (ev.getCroquis() != null && ev.getCroquis().length > 0));
            res.put("tiposExistentes", tipos);
            return ResponseEntity.ok(res);
        } catch (IllegalArgumentException | SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        }
    }

    // Crear o Actualizar Evento (Multipart FormData) ---
    @PostMapping(value = "/eventos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> guardarEvento(
            @RequestParam(name = "id", required = false) Long id,
            @RequestParam("nombre") String nombre,
            @RequestParam(name = "descripcion", required = false) String descripcion,
            @RequestParam("categoria") String categoria,
            @RequestParam("lugar") String lugar,
            @RequestParam("fechaHoraEvento") String fechaHoraEvento,
            @RequestParam(name = "capacidad", required = false) Integer capacidad,
            @RequestParam(name = "modalidadAsientos", defaultValue = "GENERAL") String modalidadAsientos,
            @RequestParam(name = "estadoEvento", defaultValue = "DISPONIBLE") String estadoEvento,
            @RequestParam(name = "imagenFile", required = false) MultipartFile imagenFile,
            @RequestParam(name = "croquisFile", required = false) MultipartFile croquisFile,
            @RequestParam(name = "tipoId", required = false) List<String> tipoId,
            @RequestParam(name = "tipoNombre", required = false) List<String> tipoNombre,
            @RequestParam(name = "tipoPrecio", required = false) List<Double> tipoPrecio,
            @RequestParam(name = "tipoAforo", required = false) List<Integer> tipoAforo,
            @RequestParam(name = "tipoDescripcion", required = false) List<String> tipoDescripcion,
            @AuthenticationPrincipal UserDetails user) {
        try {
            Evento datos = new Evento();
            datos.setId(id);
            datos.setNombre(nombre);
            datos.setDescripcion(descripcion);
            datos.setCategoria(categoria);
            datos.setLugar(lugar);
            datos.setFechaHoraEvento(LocalDateTime.parse(fechaHoraEvento));
            datos.setCapacidad(capacidad);
            datos.setModalidadAsientos(modalidadAsientos);
            try {
                datos.setEstadoEvento(EstadoEventoENUM.valueOf(estadoEvento));
            } catch (IllegalArgumentException ignored) {
                datos.setEstadoEvento(EstadoEventoENUM.DISPONIBLE);
            }

            Evento guardado = organizadorService.procesarYGuardarEvento(
                    datos, imagenFile, croquisFile, organizadorActual(user).getId(),
                    convertirIds(tipoId), tipoNombre, tipoPrecio, tipoAforo, tipoDescripcion
            );
            return ResponseEntity.ok(Map.of("id", guardado.getId(), "mensaje", "Evento guardado correctamente."));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", e.getMessage()));
        }
    }

    // Eliminar Evento ---
    @DeleteMapping("/eventos/{id}")
    public ResponseEntity<?> eliminarEvento(@PathVariable Long id, @AuthenticationPrincipal UserDetails user) {
        try {
            organizadorService.eliminarEvento(id, organizadorActual(user).getId());
            return ResponseEntity.ok(Map.of("mensaje", "Evento eliminado."));
        } catch (IllegalStateException | IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        }
    }

    private static List<Long> convertirIds(List<String> ids) {
        List<Long> resultado = new ArrayList<>();
        if (ids == null) return resultado;
        for (String id : ids) {
            try {
                resultado.add(id == null || id.isBlank() ? null : Long.parseLong(id.trim()));
            } catch (NumberFormatException e) {
                resultado.add(null);
            }
        }
        return resultado;
    }
}