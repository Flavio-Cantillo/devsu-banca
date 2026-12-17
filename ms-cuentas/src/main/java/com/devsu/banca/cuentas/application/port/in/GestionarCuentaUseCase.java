package com.devsu.banca.cuentas.application.port.in;

import com.devsu.banca.cuentas.application.Pagina;
import com.devsu.banca.cuentas.domain.model.TipoCuenta;

public interface GestionarCuentaUseCase {

    CuentaVista crear(CrearCuentaComando comando);

    CuentaVista obtener(String numeroCuenta);

    Pagina<CuentaVista> listar(String clienteId, int pagina, int tamano);

    CuentaVista actualizar(String numeroCuenta, TipoCuenta tipoCuenta, boolean estado);

    CuentaVista actualizarParcialmente(String numeroCuenta, TipoCuenta tipoCuenta, Boolean estado);
}
