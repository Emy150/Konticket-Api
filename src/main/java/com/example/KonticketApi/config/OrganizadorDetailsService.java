package com.example.KonticketApi.config;

import com.example.KonticketApi.model.Asistente;
import com.example.KonticketApi.model.Organizador;
import com.example.KonticketApi.repository.AsistenteRepository;
import com.example.KonticketApi.repository.OrganizadorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.example.KonticketApi.model.Administrador;
import com.example.KonticketApi.repository.AdministradorRepository;

import java.util.Optional;

@Service
public class OrganizadorDetailsService implements UserDetailsService {

    @Autowired
    private OrganizadorRepository organizadorRepository;

    @Autowired
    private AsistenteRepository asistenteRepository;

    @Autowired
    private AdministradorRepository administradorRepository;


    @Override
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {

        // 1. Buscar administrador
        Optional<Administrador> administrador = administradorRepository.findByCorreo(correo);

        if (administrador.isPresent()) {
            return User.builder()
                    .username(administrador.get().getCorreo())
                    .password(administrador.get().getContrasenia())
                    .roles("ADMIN")
                    .build();
        }

        // 2. Buscar organizador
        Optional<Organizador> organizador = organizadorRepository.findByCorreo(correo);

        if (organizador.isPresent()) {
            return User.builder()
                    .username(organizador.get().getCorreo())
                    .password(organizador.get().getContrasenia())
                    .roles("ORGANIZADOR")
                    .build();
        }

        // 3. Buscar asistente
        Asistente asistente = asistenteRepository.findByCorreo(correo)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Usuario no encontrado con correo: " + correo
                        )
                );

        return User.builder()
                .username(asistente.getCorreo())
                .password(asistente.getContrasenia())
                .roles("ASISTENTE")
                .build();
    }


}

