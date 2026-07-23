package com.angel.medicos.service;


import com.angel.commons.clients.CitaClient;
import com.angel.commons.dto.medicos.MedicoRequest;
import com.angel.commons.dto.medicos.MedicoResponse;
import com.angel.commons.enums.DisponibilidadMedico;
import com.angel.commons.enums.EspecialidadMedico;
import com.angel.commons.enums.EstadoRegistro;
import com.angel.commons.exceptions.EntidadRelacionadaException;
import com.angel.commons.exceptions.RecursoNoEncontradoException;
import com.angel.medicos.entity.Medico;
import com.angel.medicos.mapper.MedicoMapper;
import com.angel.medicos.repository.MedicoRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
@Transactional
@Slf4j
public class MedicoServiceImpl implements MedicoService{

    private final MedicoRepository medicoRepository;
    private final MedicoMapper medicoMapper;
    private final CitaClient citaClient;

    @Override
    @Transactional(readOnly = true)
    public MedicoResponse obtenerMedicoPorIdSinEstado(Long id) {

        log.info("Buscando médico sin estado con id {}", id);

        return medicoMapper.entidadAResponse(medicoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Médico sin estado no encontrado con id: " + id)));
    }

    @Override
    public void actualizarDisponibilidadMedico(Long idMedico, Long idDisponibilidad) {

        Medico medico = obtenerMedicoActivoOException(idMedico);

        log.info("Actualizando la disponibilidad del médico con id: {}", idMedico);

        DisponibilidadMedico nuevaDisponibilidad = DisponibilidadMedico
                .obtenerDisponibilidadPorCodigo(idDisponibilidad);

        DisponibilidadMedico anteriorDisponibilidad = medico.getDisponibilidad();

        medico.actualizarDisponibilidad(nuevaDisponibilidad);

        log.info("Disponibilidad del médico con id {} cambió de {} a {}",
                idMedico, anteriorDisponibilidad, nuevaDisponibilidad);
    }

    @Override
    public List<MedicoResponse> listar() {

        log.info("Listando medicos");

        return medicoRepository.findByEstadoRegistro(EstadoRegistro.ACTIVO).stream()
                .map(medicoMapper::entidadAResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MedicoResponse obtenerPorId(Long id) {
        log.info("Buscando médico activo con id {} ", id);

        return medicoMapper.entidadAResponse(obtenerMedicoActivoOException(id));
    }

    @Override
    public MedicoResponse registrar(MedicoRequest request) {

        log.info("Registrando nuevo médico {}", request.nombre());

        validarDatosUnicos(request);

        Medico medico = medicoMapper.requestAEntidad(request);

        medico.actualizarEspecialidad(
                EspecialidadMedico.obtenerEspecialidadPorCodigo(request.idEspecialidad())
        );

        medicoRepository.save(medico);

        log.info("Nuevo médico registrado: {}", medico.getNombre());

        return medicoMapper.entidadAResponse(medico);
    }

    @Override
    public MedicoResponse actualizar(MedicoRequest request, Long id) {

        Medico medico = obtenerMedicoActivoOException(id);

        log.info("Actualizando Médico con id: {}", id);

        validarSinCitasBloqueantes(id);

        validarCambiosUnicos(request, id);

        medico.actualizar(
                request.nombre(),
                request.apellidoPaterno(),
                request.apellidoMaterno(),
                request.edad(),
                request.email(),
                request.telefono(),
                request.cedulaProfesional(),
                EspecialidadMedico.obtenerEspecialidadPorCodigo(request.idEspecialidad()));

        log.info("Médico actualizado con éxito: {}", id);

        return medicoMapper.entidadAResponse(medico);
    }

    @Override
    public void eliminar(Long id) {
        Medico medico = obtenerMedicoActivoOException(id);

        log.info("Eliminando Médico con id: {}", id);

        validarSinCitasBloqueantes(id);

        medico.eliminar();

        log.info("Médico con id {} ha sido eliminado", id);
    }

    private void validarSinCitasBloqueantes(Long idMedico) {
        log.info("Validando que el médico {} no tenga citas confirmadas o en curso...", idMedico);

        Boolean tieneCitasBloqueantes = citaClient.tieneMedicoCitasBloqueantes(idMedico);

        if (Boolean.TRUE.equals(tieneCitasBloqueantes)) {
            throw new EntidadRelacionadaException(
                    "No se puede actualizar ni eliminar al médico con id " + idMedico
                            + " porque tiene citas en estado confirmada o en curso");
        }
    }

    private Medico obtenerMedicoActivoOException(Long id) {

        log.info("Buscando medico con id {} ", id);

        return medicoRepository.findByIdAndEstadoRegistro(id, EstadoRegistro.ACTIVO)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Médico activo no encontrado con id: " + id));

    }


    public void validarDatosUnicos(MedicoRequest request) {

        log.info("Validando email único...");

        if (medicoRepository.existsByEmailIgnoreCaseAndEstadoRegistro(
                request.email().trim(), EstadoRegistro.ACTIVO)) {
            throw new IllegalArgumentException("Ya existe un médico activo registrado con el email: " + request.email());
        }

        log.info("Validando teléfono único...");

        if (medicoRepository.existsByTelefonoAndEstadoRegistro(
                request.telefono().trim(), EstadoRegistro.ACTIVO)) {
            throw new IllegalArgumentException("Ya existe un médico activo registrado con el teléfono: " + request.telefono());
        }

        log.info("Validando cédula profesional única...");

        if (medicoRepository.existsByCedulaProfesionalIgnoreCaseAndEstadoRegistro(
                request.cedulaProfesional().trim(), EstadoRegistro.ACTIVO)) {
            throw new IllegalArgumentException("Ya existe un médico activo registrado con la cédula profesional: " + request.cedulaProfesional());
        }
    }


    public void validarCambiosUnicos(MedicoRequest request, Long id) {

        log.info("Validando cambio en email único...");

        if (medicoRepository.existsByEmailIgnoreCaseAndEstadoRegistroAndIdNot(
                request.email().trim(), EstadoRegistro.ACTIVO, id)) {
            throw new IllegalArgumentException("Ya existe un médico activo registrado con el email: " + request.email());
        }

        log.info("Validando cambio en teléfono único...");

        if (medicoRepository.existsByTelefonoAndEstadoRegistroAndIdNot(
                request.telefono().trim(), EstadoRegistro.ACTIVO, id)) {
            throw new IllegalArgumentException("Ya existe un médico activo registrado con el teléfono: " +
                    request.telefono());
        }

        log.info("Validando cambio en cédula profesional única...");

        if (medicoRepository.existsByCedulaProfesionalIgnoreCaseAndEstadoRegistroAndIdNot(
                request.cedulaProfesional().trim(), EstadoRegistro.ACTIVO, id)) {
            throw new IllegalArgumentException("Ya existe un médico activo registrado con la cédula profesional: " +
                    request.cedulaProfesional());
        }
    }

}
