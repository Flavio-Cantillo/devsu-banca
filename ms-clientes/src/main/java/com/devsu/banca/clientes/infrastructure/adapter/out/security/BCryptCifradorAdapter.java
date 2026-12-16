package com.devsu.banca.clientes.infrastructure.adapter.out.security;

import com.devsu.banca.clientes.application.port.out.CifradorContrasenaPort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BCryptCifradorAdapter implements CifradorContrasenaPort {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);

    @Override
    public String cifrar(String contrasenaPlano) {
        return encoder.encode(contrasenaPlano);
    }
}
