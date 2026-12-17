package com.devsu.banca.cuentas.application.port.in;

import com.devsu.banca.cuentas.application.Pagina;
import com.devsu.banca.cuentas.domain.model.Movimiento;

public interface GestionarMovimientoUseCase {

    ResultadoMovimiento registrar(RegistrarMovimientoComando comando);

    Movimiento obtener(Long id);

    Pagina<Movimiento> listar(String numeroCuenta, int pagina, int tamano);

    Movimiento actualizarDescripcion(Long id, String descripcion);
}
