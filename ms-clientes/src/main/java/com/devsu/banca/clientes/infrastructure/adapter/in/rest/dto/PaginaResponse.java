package com.devsu.banca.clientes.infrastructure.adapter.in.rest.dto;

import com.devsu.banca.clientes.application.Pagina;

import java.util.List;
import java.util.function.Function;

public record PaginaResponse<T>(List<T> contenido, int pagina, int tamano, long totalElementos, int totalPaginas) {

    public static <D, T> PaginaResponse<T> de(Pagina<D> pagina, Function<D, T> mapper) {
        Pagina<T> mapeada = pagina.map(mapper);
        return new PaginaResponse<>(mapeada.contenido(), mapeada.pagina(), mapeada.tamano(),
                mapeada.totalElementos(), mapeada.totalPaginas());
    }
}
