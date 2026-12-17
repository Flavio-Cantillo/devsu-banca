package com.devsu.banca.cuentas.application.port.in;

import java.time.LocalDate;

public interface GenerarEstadoCuentaUseCase {

    EstadoCuenta generar(String clienteId, LocalDate desde, LocalDate hasta);
}
