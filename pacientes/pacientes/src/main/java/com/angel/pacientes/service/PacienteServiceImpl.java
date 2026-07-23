package com.angel.pacientes.service;


import com.angel.commons.clients.CitaClient;
import com.angel.commons.dto.Pacientes.PacienteRequest;
import com.angel.commons.dto.Pacientes.PacienteResponse;
import com.angel.commons.enums.EstadoRegistro;
import com.angel.commons.exceptions.EntidadRelacionadaException;
import com.angel.commons.exceptions.RecursoNoEncontradoException;
import com.angel.pacientes.entity.Paciente;
import com.angel.pacientes.mapper.PacienteMapper;
import com.angel.pacientes.repository.PacienteRepository;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
@Transactional
@Slf4j
public class PacienteServiceImpl implements PacienteService {

    private final PacienteRepository pacienteRepository;
    private final PacienteMapper pacienteMapper;
    private final CitaClient citaClient;


    @Override
    @Transactional(readOnly = true)
    public PacienteResponse obtenerPacientePorIdSinEstado(Long id) {
        log.info("Buscando paciente sin estado con id {} ", id);

        return pacienteMapper.entidadAResponse(pacienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Paciente sin estado no encontrado con id " + id)));
    }

    @Override
    public List<PacienteResponse> listar() {
        log.info("Listando pacientes...");

        return pacienteRepository.findByEstadoRegistro(EstadoRegistro.ACTIVO).stream()
                .map(pacienteMapper::entidadAResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PacienteResponse obtenerPorId(Long id) {
        log.info("Buscando paciente activo con id {} ", id);

        return pacienteMapper.entidadAResponse(obtenerPacienteOException(id));
    }

    @Override
    public PacienteResponse registrar(PacienteRequest request) {

        log.info("Registrando nuevo paciente {} ",request.nombre());

        validarDatosUnicos(request);

        Paciente paciente = pacienteMapper.requestAEntidad(request);

        paciente.asignarImc();
        paciente.asignarNumExpediente();

        pacienteRepository.save(paciente);

        log.info("Nuevo paciente registrado: {} ", paciente.getNombre());

        return pacienteMapper.entidadAResponse(paciente);
    }

    @Override
    public PacienteResponse actualizar(PacienteRequest request, Long id) {

       Paciente paciente = obtenerPacienteOException(id);
       log.info("Actualizando pacientes con id: {} ", id);

       validarSinCitasBloqueantes(id);

       validarCambiosUnicos(request, id);

       paciente.actualizar(
               request.nombre(),
               request.apellidoPaterno(),
               request.apellidoMaterno(),
               request.edad(),
               request.peso(),
               request.estatura(),
               request.email(),
               request.telefono(),
               request.direccion()
       );

       log.info("Paciente actualiado con exito: {} ", paciente.getNombre());

        return pacienteMapper.entidadAResponse(paciente);
    }

    @Override
    public void eliminar(Long id) {

        Paciente paciente = obtenerPacienteOException(id);

        log.info("Eliminando paciente con id {} ", id);

        validarSinCitasBloqueantes(id);

        paciente.eliminar();

        log.info("Paciente con id {} ha sido eliminado", id);

    }

    private void validarSinCitasBloqueantes(Long idPaciente) {
        log.info("Validando que el paciente {} no tenga citas confirmadas o en curso...", idPaciente);

        Boolean tieneCitasBloqueantes = citaClient.tienePacienteCitasBloqueantes(idPaciente);

        if (Boolean.TRUE.equals(tieneCitasBloqueantes)) {
            throw new EntidadRelacionadaException(
                    "No se puede actualizar ni eliminar al paciente con id " + idPaciente
                            + " porque tiene citas en estado confirmada o en curso");
        }
    }

    private Paciente obtenerPacienteOException(Long id){
        log.info("Buscando paciente con id {} ", id);
        return pacienteRepository.findByIdAndEstadoRegistro(id, EstadoRegistro.ACTIVO)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                   "Paciente activo no encontrado con id "+id
                ));
    }

    public void validarDatosUnicos(PacienteRequest request) {
        log.info("Validando email unico...");

        if(pacienteRepository.existsByEmailIgnoreCaseAndEstadoRegistro(
                request.email().trim(), EstadoRegistro.ACTIVO)){
            throw new IllegalArgumentException("Ya existe un paciente activo con registrado con el email: "+request.email());
        }

        log.info("Validando telefono unico...");

        if(pacienteRepository.existsByTelefonoAndEstadoRegistro(
                request.telefono().trim(), EstadoRegistro.ACTIVO)) {
            throw new IllegalArgumentException("Ya existe un paciente activo registrado con el teléfono: " + request.telefono());
        }

    }// FIN DEL METODO


    public void validarCambiosUnicos(PacienteRequest request, Long id){

        log.info("Validando email unico...");

        if(pacienteRepository.existsByEmailIgnoreCaseAndEstadoRegistroAndIdNot(
                request.email().trim(), EstadoRegistro.ACTIVO, id)) {
            throw new IllegalArgumentException("Ya existe un paciente activo registrado con el email: " + request.email());
        }

        log.info("Validando cambio en teléfono único...");

        if(pacienteRepository.existsByTelefonoAndEstadoRegistroAndIdNot(
                request.telefono().trim(), EstadoRegistro.ACTIVO, id)) {
            throw new IllegalArgumentException("Ya existe un paciente activo registrado con el teléfono: " +
                    request.telefono());
        }
    }


}// FIN DE LA CLASE PACIENTESERVICEIMPL
