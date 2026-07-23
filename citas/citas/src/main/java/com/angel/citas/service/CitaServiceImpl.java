package com.angel.citas.service;

import com.angel.citas.dto.CitaRequest;
import com.angel.citas.dto.CitaResponse;
import com.angel.citas.entity.Cita;
import com.angel.citas.enums.EstadoCita;
import com.angel.citas.mapper.CitaMapper;
import com.angel.citas.repository.CitaRepository;
import com.angel.commons.clients.MedicoClient;
import com.angel.commons.clients.PacienteClient;
import com.angel.commons.dto.Pacientes.PacienteResponse;
import com.angel.commons.dto.medicos.MedicoResponse;
import com.angel.commons.enums.DisponibilidadMedico;
import com.angel.commons.enums.EstadoRegistro;
import com.angel.commons.exceptions.RecursoNoEncontradoException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@AllArgsConstructor
@Transactional
@Slf4j
public class CitaServiceImpl implements CitaService {

    private final CitaRepository citaRepository;
    private final CitaMapper citaMapper;
    private final MedicoClient medicoClient;
    private final PacienteClient pacienteClient;

    private static final Set<EstadoCita> ESTADOS_CITA_ACTIVA =
            EnumSet.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA, EstadoCita.EN_CURSO);

    private static final Set<EstadoCita> ESTADOS_CITA_BLOQUEANTE =
            EnumSet.of(EstadoCita.CONFIRMADA, EstadoCita.EN_CURSO);


    @Override
    public void actualizarEstadoCita(Long idCita, Long idEstadoCita) {
        Cita cita = obtenerCitaOException(idCita);

        log.info("Actualizando estado de la cita con id: {}", idCita);

        EstadoCita nuevoEstado = EstadoCita.obtenerEstadoCitaPorCodigo(idEstadoCita);

        cita.actualizarEstadoCita(nuevoEstado);

        sincronizarDisponibilidadMedico(cita.getIdMedico(), nuevoEstado);

        log.info("Estado de la cita {} actualizado correctamente", idCita);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CitaResponse> listar() {

        log.info("Listando todas las citas activas");

        return citaRepository.findByEstadoRegistro(EstadoRegistro.ACTIVO).stream()
                .map(cita -> citaMapper.entidadAResponse(
                        cita,
                        obtenerPacienteSinEstado(cita.getIdPaciente()),
                        obtenerMedicoSinEstado(cita.getIdMedico())
                )).toList();
    }

    @Override
    public CitaResponse obtenerPorId(Long id) {
        Cita cita = obtenerCitaOException(id);

        return citaMapper.entidadAResponse(
                cita,
                obtenerPacienteSinEstado(cita.getIdPaciente()),
                obtenerMedicoSinEstado(cita.getIdMedico()));
    }

    @Override
    public CitaResponse registrar(CitaRequest request) {
        log.info("Registrando nueva cita: {}", request);

        validarPacienteParaNuevaCita(request.idPaciente());
        validarMedicoDisponibleParaCita(request.idMedico());

        Cita cita = citaMapper.requestAEntidad(request);

        citaRepository.save(cita);

        sincronizarDisponibilidadMedico(cita.getIdMedico(), cita.getEstadoCita());

        log.info("Cita registrada exitosamente");

        return citaMapper.entidadAResponse(
                cita,
                obtenerPacienteSinEstado(cita.getIdPaciente()),
                obtenerMedicoSinEstado(cita.getIdMedico()));
    }

    @Override
    public CitaResponse actualizar(CitaRequest request, Long id) {
        Cita cita = obtenerCitaOException(id);

        log.info("Actualizando cita con id: {}", id);

        Long idPacienteAnterior = cita.getIdPaciente();
        Long idMedicoAnterior = cita.getIdMedico();

        boolean cambiaPaciente = !idPacienteAnterior.equals(request.idPaciente());
        boolean cambiaMedico = !idMedicoAnterior.equals(request.idMedico());

        if (cambiaPaciente) {
            validarPacienteSinOtraCitaActiva(request.idPaciente(), id);
        }

        if (cambiaMedico) {
            // El nuevo médico debe existir, estar ACTIVO y DISPONIBLE
            validarMedicoDisponibleParaCita(request.idMedico());
        }

        // Lanza 409 si la cita no está en PENDIENTE/CONFIRMADA (regla validada dentro de la entidad)
        cita.actualizar(
                request.idPaciente(),
                request.idMedico(),
                request.fechaCita(),
                request.sintomas());

        if (cambiaMedico) {
            log.info("Liberando al médico anterior {} por cambio de médico en la cita {}",
                    idMedicoAnterior, id);
            medicoClient.actualizarDisponibilidadMedico(
                    idMedicoAnterior, DisponibilidadMedico.DISPONIBLE.getCodigo());

            sincronizarDisponibilidadMedico(request.idMedico(), cita.getEstadoCita());
        }

        log.info("Cita actualizada con id: {}", id);

        return citaMapper.entidadAResponse(
                cita,
                obtenerPacienteSinEstado(cita.getIdPaciente()),
                obtenerMedicoSinEstado(cita.getIdMedico()));
    }

    @Override
    public void eliminar(Long id) {
        Cita cita = obtenerCitaOException(id);

        log.info("Eliminando cita con id: {}", id);

        EstadoCita estadoAntesDeEliminar = cita.getEstadoCita();

        cita.eliminar();

        if (estadoAntesDeEliminar == EstadoCita.PENDIENTE) {
            log.info("Liberando al médico {} porque su cita pendiente fue eliminada", cita.getIdMedico());
            medicoClient.actualizarDisponibilidadMedico(
                    cita.getIdMedico(), DisponibilidadMedico.DISPONIBLE.getCodigo());
        }

        log.info("Cita con id {} ha sido marcada como eliminada", id);
    }


    @Override
    @Transactional(readOnly = true)
    public boolean existePacienteConCitaBloqueante(Long idPaciente) {
        log.info("Verificando citas bloqueantes (CONFIRMADA/EN_CURSO) del paciente {}", idPaciente);

        return citaRepository.existsByIdPacienteAndEstadoRegistroAndEstadoCitaIn(
                idPaciente, EstadoRegistro.ACTIVO, ESTADOS_CITA_BLOQUEANTE);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeMedicoConCitaBloqueante(Long idMedico) {
        log.info("Verificando citas bloqueantes (CONFIRMADA/EN_CURSO) del médico {}", idMedico);

        return citaRepository.existsByIdMedicoAndEstadoRegistroAndEstadoCitaIn(
                idMedico, EstadoRegistro.ACTIVO, ESTADOS_CITA_BLOQUEANTE);
    }

    private Cita obtenerCitaOException(Long id){
        return  citaRepository.findByIdAndEstadoRegistro(id, EstadoRegistro.ACTIVO).orElseThrow(
                () ->  new RecursoNoEncontradoException("Cita activa no encontrada con id: "+id)
        );
    }

    private void sincronizarDisponibilidadMedico(Long idMedico, EstadoCita estadoCita) {
        DisponibilidadMedico disponibilidadResultante = estadoCita.getDisponibilidadMedicoResultante();

        log.info("Sincronizando disponibilidad del médico {} a {} por estado de cita {}",
                idMedico, disponibilidadResultante, estadoCita);

        medicoClient.actualizarDisponibilidadMedico(idMedico, disponibilidadResultante.getCodigo());
    }


    private void validarPacienteParaNuevaCita(Long idPaciente) {
        validarPacienteSinOtraCitaActiva(idPaciente, null);
    }

    private void validarPacienteSinOtraCitaActiva(Long idPaciente, Long idCitaExcluir) {
        // Lanza 404 vía FeignException si el paciente no existe o no está ACTIVO
        obtenerPacienteActivo(idPaciente);

        log.info("Validando que el paciente {} no tenga ya otra cita activa...", idPaciente);

        boolean tieneCitaActiva = (idCitaExcluir == null)
                ? citaRepository.existsByIdPacienteAndEstadoRegistroAndEstadoCitaIn(
                        idPaciente, EstadoRegistro.ACTIVO, ESTADOS_CITA_ACTIVA)
                : citaRepository.existsByIdPacienteAndEstadoRegistroAndEstadoCitaInAndIdNot(
                        idPaciente, EstadoRegistro.ACTIVO, ESTADOS_CITA_ACTIVA, idCitaExcluir);

        if (tieneCitaActiva) {
            throw new IllegalStateException(
                    "El paciente con id " + idPaciente
                            + " ya tiene una cita activa (pendiente, confirmada o en curso)");
        }
    }

    private void validarMedicoDisponibleParaCita(Long idMedico) {
        // Lanza 404 vía FeignException si el médico no existe o no está ACTIVO
        MedicoResponse medico = obtenerActivo(idMedico);

        log.info("Validando que el médico {} esté disponible...", idMedico);

        if (!DisponibilidadMedico.DISPONIBLE.getCodigo().equals(medico.idDisponibilidad())) {
            throw new IllegalStateException(
                    "El médico con id " + idMedico + " no se encuentra disponible actualmente");
        }
    }



    private MedicoResponse obtenerActivo(Long id) {
        log.info("Buscando médico activo con id {} en el servicio remoto...", id);
        return medicoClient.obtenerMedicoActivoPorId(id);
    }

    private MedicoResponse obtenerMedicoSinEstado(Long id) {
        log.info("Buscando médico sin estado con id {} en el servicio remoto...", id);
        return medicoClient.obtenerMedicoSinEstadoPorId(id);
    }

    // ---  PACIENTES

    private PacienteResponse obtenerPacienteActivo(Long id) {
        log.info("Buscando paciente activo con id {} en el servicio remoto...", id);
        return pacienteClient.obtenerPacienteActivoPorId(id);

    }

private PacienteResponse obtenerPacienteSinEstado(Long id) {

    log.info("Buscando paciente sin estado con id {} en el servicio remoto...", id);

    return pacienteClient.obtenerPacienteSinEstadoPorId(id);
}



}// FIN DE LA CLASE IMPL
