package com.example.Proyecto_Eventos_Venta_Boletos.controller;

import com.example.Proyecto_Eventos_Venta_Boletos.dto.request.LoginRequestDTO;
import com.example.Proyecto_Eventos_Venta_Boletos.dto.request.RegisterRequestDTO;
import com.example.Proyecto_Eventos_Venta_Boletos.dto.response.AuthResponseDTO;
import com.example.Proyecto_Eventos_Venta_Boletos.config.JwtService;
import com.example.Proyecto_Eventos_Venta_Boletos.exception.BadRequestException;
import com.example.Proyecto_Eventos_Venta_Boletos.model.Asistente;
import com.example.Proyecto_Eventos_Venta_Boletos.repository.AsistenteRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private AsistenteRepository asistenteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDTO request) {
        try {
            // Valida las credenciales contra la BD cifradas con BCrypt
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );

            UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
            String token = jwtService.generateToken(userDetails.getUsername());

            String role = userDetails.getAuthorities().stream()
                    .findFirst()
                    .map(authority -> authority.getAuthority())
                    .orElse("ROLE_ORGANIZADOR");

            AuthResponseDTO response = AuthResponseDTO.builder()
                    .token(token)
                    .type("Bearer")
                    .email(userDetails.getUsername())
                    .rol(role)
                    .build();

            return ResponseEntity.ok(response);

        } catch (AuthenticationException e) {
            // Estilo exacto del profesor para credenciales inválidas (HTTP 401)
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Credenciales inválidas"));
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequestDTO request) {
        String correoNormalizado = request.getCorreo().trim().toLowerCase();

        if (asistenteRepository.existsByCorreo(correoNormalizado)) {
            throw new BadRequestException("Ya existe una cuenta registrada con este correo electrónico.");
        }

        Asistente nuevoAsistente = Asistente.builder()
                .nombre(request.getNombre().trim())
                .telefono(request.getTelefono().trim())
                .correo(correoNormalizado)
                .contrasenia(passwordEncoder.encode(request.getContrasenia()))
                .fechaNacimiento(request.getFechaNacimiento())
                .build();

        asistenteRepository.save(nuevoAsistente);

        String token = jwtService.generateToken(nuevoAsistente.getCorreo());

        AuthResponseDTO response = AuthResponseDTO.builder()
                .token(token)
                .type("Bearer")
                .email(nuevoAsistente.getCorreo())
                .rol("ROLE_ASISTENTE")
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


}