package com.example.Proyecto_Eventos_Venta_Boletos.config;

import com.example.Proyecto_Eventos_Venta_Boletos.model.Asistente;
import com.example.Proyecto_Eventos_Venta_Boletos.model.Organizador;
import com.example.Proyecto_Eventos_Venta_Boletos.repository.AsistenteRepository;
import com.example.Proyecto_Eventos_Venta_Boletos.repository.OrganizadorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class OrganizadorDetailsService implements UserDetailsService {

    @Autowired
    private OrganizadorRepository organizadorRepository;

    @Autowired
    private AsistenteRepository asistenteRepository;

    @Override
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        Optional<Organizador> organizador = organizadorRepository.findByCorreo(correo);
        if (organizador.isPresent()) {
            return User.builder()
                    .username(organizador.get().getCorreo())
                    .password(organizador.get().getContrasenia())
                    .roles("ORGANIZADOR")
                    .build();
        }

        Asistente asistente = asistenteRepository.findByCorreo(correo)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado con correo: " + correo));

        return User.builder()
                .username(asistente.getCorreo())
                .password(asistente.getContrasenia())
                .roles("ASISTENTE")
                .build();
    }
}