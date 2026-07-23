package com.angel.authorization.services;

import com.angel.authorization.dto.UsuarioRequest;
import com.angel.authorization.dto.UsuarioResponse;

import java.util.Set;

public interface UsuarioService {

    Set<UsuarioResponse> listar();

    UsuarioResponse registrar(UsuarioRequest request);

    UsuarioResponse eliminar(String username);

}
