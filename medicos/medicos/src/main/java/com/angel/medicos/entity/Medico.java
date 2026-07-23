package com.angel.medicos.entity;

import com.angel.commons.enums.DisponibilidadMedico;
import com.angel.commons.enums.EspecialidadMedico;
import com.angel.commons.enums.EstadoRegistro;
import com.angel.commons.utils.StringCustomUtils;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Table(name = "MEDICOS")
public class Medico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_MEDICO")
    private Long id;

    @Column(name = "NOMBRE", nullable = false, length = 50)
    private String nombre;

    @Column(name = "APELLIDO_PATERNO", nullable = false, length = 50)
    private String apellidoPaterno;

    @Column(name = "APELLIDO_MATERNO", nullable = false, length = 50)
    private String apellidoMaterno;

    @Column(name = "EDAD", nullable = false)
    private Integer edad;

    @Column(name = "EMAIL", nullable = false, length = 100)
    private String email;

    @Column(name = "TELEFONO", nullable = false, length = 10)
    private String telefono;

    @Column(name = "CEDULA_PROFESIONAL", nullable = false, length = 12)
    private String cedulaProfesional;

    @Enumerated(EnumType.STRING)
    @Column(name = "ESPECIALIDAD", nullable = false, length = 30)
    private EspecialidadMedico especialidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "DISPONIBILIDAD", nullable = false, length = 30)
    private DisponibilidadMedico disponibilidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "ESTADO_REGISTRO", nullable = false, length = 30)
    @Builder.Default
    private EstadoRegistro estadoRegistro = EstadoRegistro.ACTIVO;

    public void actualizar(String nombre, String apellidoPaterno, String apellidoMaterno,
                           Integer edad, String email, String telefono, String cedulaProfesional,
                           EspecialidadMedico especialidad) {

        validarNoEliminado();

        validarDatos(nombre, apellidoPaterno, apellidoMaterno, edad, email, telefono,
                cedulaProfesional, especialidad, disponibilidad);

        actualizarEspecialidad(especialidad);

        this.nombre = nombre.trim();
        this.apellidoPaterno = apellidoPaterno.trim();
        this.apellidoMaterno = apellidoMaterno.trim();
        this.edad = edad;
        this.email = email.trim();
        this.telefono = telefono.trim();
        this.cedulaProfesional = cedulaProfesional.trim();
        //this.disponibilidad = disponibilidad;
    }

    public void cambiarDisponibilidad(DisponibilidadMedico disponibilidad) {
        if (disponibilidad == null) {
            throw new IllegalArgumentException("La disponibilidad es requerida");
        }
        this.disponibilidad = disponibilidad;
    }

    public void eliminar() {
        this.estadoRegistro = EstadoRegistro.ELIMINADO;
    }

    private void validarNoEliminado() {
        if (this.estadoRegistro == EstadoRegistro.ELIMINADO)
            throw new IllegalStateException("El médico ya está eliminado");
    }

    public void actualizarDisponibilidad(DisponibilidadMedico nuevaDisponibilidad) {
        validarNoEliminado();

        if (nuevaDisponibilidad == null)
            throw new IllegalArgumentException("La disponibilidad es requerida");

        this.disponibilidad = nuevaDisponibilidad;
    }

    public void actualizarEspecialidad(EspecialidadMedico nuevaEspecialidad) {
        validarNoEliminado();

        if (nuevaEspecialidad == null)
            throw new IllegalArgumentException("La disponibilidad es requerida");

        this.especialidad = nuevaEspecialidad;
    }


    private void validarDatos(String nombre, String apellidoPaterno, String apellidoMaterno,
                              Integer edad, String email, String telefono, String cedulaProfesional,
                              EspecialidadMedico especialidad, DisponibilidadMedico disponibilidad) {

        StringCustomUtils.validarTamanio(nombre, 3, 50,
                "El nombre es requerido y debe tener entre 3 y 50 caracteres");

        StringCustomUtils.validarTamanio(apellidoPaterno, 3, 50,
                "El apellido paterno es requerido y debe tener entre 3 y 50 caracteres");

        StringCustomUtils.validarTamanio(apellidoMaterno, 3, 50,
                "El apellido materno es requerido y debe tener entre 3 y 50 caracteres");

        StringCustomUtils.validarTamanio(email, 5, 100,
                "El email es requerido y debe tener entre 5 y 100 caracteres");

        StringCustomUtils.validarTamanio(telefono, 10, 10,
                "El teléfono es requerido y debe tener 10 dígitos");

        StringCustomUtils.validarTamanio(cedulaProfesional, 12, 12,
                "La cédula profesional es requerida y debe tener exactamente 12 caracteres");

        if (edad == null || edad < 18 || edad > 100) {
            throw new IllegalArgumentException("La edad debe estar entre 18 y 100 años");
        }
        if (especialidad == null) {
            throw new IllegalArgumentException("La especialidad es requerida");
        }
        if (disponibilidad == null) {
            throw new IllegalArgumentException("La disponibilidad es requerida");
        }
    }

} // FIN DE LA CLASE MEDICO