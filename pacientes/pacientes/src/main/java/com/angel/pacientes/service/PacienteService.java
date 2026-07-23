package com.angel.pacientes.service;

import com.angel.commons.dto.Pacientes.PacienteRequest;
import com.angel.commons.dto.Pacientes.PacienteResponse;
import com.angel.commons.service.CrudService;

public interface PacienteService extends CrudService<PacienteRequest, PacienteResponse> {
    PacienteResponse obtenerPacientePorIdSinEstado(Long id);
}
