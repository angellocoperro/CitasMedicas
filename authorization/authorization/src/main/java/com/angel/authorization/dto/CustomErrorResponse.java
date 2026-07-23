package com.angel.authorization.dto;

public record CustomErrorResponse(
        int codigo,
        String mensaje
) {
}
