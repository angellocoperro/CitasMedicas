package com.angel.commons.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "citas")
public interface CitaClient {

    @GetMapping("/internos/pacientes/{idPaciente}/tiene-citas-bloqueantes")
    Boolean tienePacienteCitasBloqueantes(@PathVariable Long idPaciente);

    @GetMapping("/internos/medicos/{idMedico}/tiene-citas-bloqueantes")
    Boolean tieneMedicoCitasBloqueantes(@PathVariable Long idMedico);

}// FIN DE LA CLASE
