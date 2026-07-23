package com.angel.authorization.services;

import com.angel.authorization.dto.LoginRequest;
import com.angel.authorization.dto.TokenResponse;

public interface AuthService {

    TokenResponse autenticar(LoginRequest request) throws Exception;

}
