package com.angel.pacientes.entity;

import com.angel.commons.enums.EstadoRegistro;
import com.angel.commons.utils.StringCustomUtils;
import com.angel.commons.utils.ValoresNumericosUtils;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "PACIENTES")
@AllArgsConstructor
@Builder
@NoArgsConstructor
@Getter
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_PACIENTE")
    private Long id;

    @Column(name = "NOMBRE", nullable = false, length = 50)
    private String nombre;

    @Column(name = "APELLIDO_PATERNO", nullable = false, length = 50)
    private String apellidoPaterno;

    @Column(name = "APELLIDO_MATERNO", nullable = false, length = 50)
    private String apellidoMaterno;

    @Column(name = "EDAD", nullable = false)
    private Short edad;

    @Column(name = "PESO", nullable = false)
    private Double peso;

    @Column(name = "ESTATURA", nullable = false)
    private Double estatura;

    @Column(name = "IMC", nullable = false)
    private Double imc;

    @Column(name = "EMAIL", nullable = false, length = 100)
    private String email;

    @Column(name = "TELEFONO", nullable = false, length = 10)
    private String telefono;

    @Column(name = "DIRECCION", nullable = false, length = 150)
    private String direccion;

    @Column(name = "NUM_EXPEDIENTE", nullable = false, length = 20)
    private String numExpediente;

    @Enumerated(EnumType.STRING)
    @Column(name = "ESTADO_REGISTRO", nullable = false)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private EstadoRegistro estadoRegistro;



    public void actualizar(String nombre, String apellidoPaterno, String apellidoMaterno,
                           Short edad, Double peso, Double estatura, String email,
                           String telefono, String direccion) {

        validarNoEliminado();

        validarDatos(nombre, apellidoPaterno, apellidoMaterno, email, telefono,
                direccion, edad, peso, estatura);

        this.nombre = nombre.trim();
        this.apellidoPaterno = apellidoPaterno.trim();
        this.apellidoMaterno = apellidoMaterno.trim();
        this.edad = edad;
        this.peso = peso;
        this.estatura = estatura;
        this.asignarImc();
        this.email = email.toLowerCase().trim();
        this.telefono = telefono.trim();
        this.direccion = direccion.trim();
        this.asignarNumExpediente();
    }

    private void validarDatos(String nombre, String apellidoPaterno, String apellidoMaterno, String email,
                              String telefono, String direccion, Short edad, Double peso, Double estatura) {
        StringCustomUtils.validarTamanio(nombre, 1, 50,
                    "El nombre es requerido y debe tener entre 1 y 50 caracteres");

        StringCustomUtils.validarTamanio(apellidoPaterno, 1, 50,
                    "El apellido paterno es requerido y debe tener entre 1 y 50 caracteres");

        StringCustomUtils.validarTamanio(apellidoMaterno, 1, 50,
                    "El apellido materno es requerido y debe tener entre 1 y 50 caracteres");

        StringCustomUtils.validarTamanio(email, 1, 100,
                    "El email es requerido y debe tener entre 1 y 100 caracteres");

        StringCustomUtils.validarTamanio(telefono, 10, 10,
                    "El teléfono es requerido y debe tener entre 1 y 50 caracteres");

        StringCustomUtils.validarTamanio(direccion, 1, 150,
                    "La dirección es requerida y debe tener entre 1 y 150 caracteres");

        ValoresNumericosUtils.validarRangoShort(edad, (short) 1, (short) 100,
                    "La edad es requerida y debe ser de 1 a 100 años");

        ValoresNumericosUtils.validarRangoDouble(peso, 0.1, 200.0,
                    "El peso es requerido y debe ser entre 0.1 a 200 kg");

        ValoresNumericosUtils.validarRangoDouble(estatura, 1, 2,
                    "La estatura es requerida y debe ser entre 1 a 2 metros");

    }

    private void validarNoEliminado() {
        if (this.estadoRegistro == EstadoRegistro.ELIMINADO)
            throw new IllegalStateException(
                    "El paciente está eliminado");
    }

    public void asignarImc() {
        validarNoEliminado();
        if (peso == null || estatura == null || estatura <= 0) {
            this.imc = 0.0;
            return;
        }
        double imcCalculado = this.peso / (this.estatura * this.estatura);

        // La tabla PACIENTES exige IMC BETWEEN 10.0 AND 50.0 (CHECK_IMC).
        if (imcCalculado < 10.0 || imcCalculado > 50.0) {
            throw new IllegalArgumentException(
                    "La combinación de peso y estatura da un IMC de "
                            + Math.round(imcCalculado * 100) / 100.0
                            + ", fuera del rango permitido (10.0 a 50.0)");
        }

        this.imc = imcCalculado;
    }

    public void asignarNumExpediente() {
        validarNoEliminado();

        if (telefono == null) {
            this.numExpediente = null;
            return;
        }
        StringBuilder expediente = new StringBuilder(telefono.length() * 2);

        for (char c : this.telefono.toCharArray())
            expediente.append(c).append("x");

        this.numExpediente = expediente.toString();
    }

    public void eliminar() {
        validarNoEliminado();
        this.estadoRegistro = EstadoRegistro.ELIMINADO;
    }




}
