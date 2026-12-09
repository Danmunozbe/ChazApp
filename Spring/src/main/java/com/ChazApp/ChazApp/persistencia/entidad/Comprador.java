package com.ChazApp.ChazApp.persistencia.entidad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

/** Cuenta de acceso del comprador. La contraseña se guarda siempre como hash BCrypt. */
@Entity
@Table(name = "compradores")
public class Comprador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "nombre_completo", nullable = false, length = 120)
    private String nombreCompleto;

    @Column(length = 30)
    private String telefono;

    @Column(length = 120)
    private String carrera;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Version
    private Long version;

    protected Comprador() {
        // Requerido por JPA
    }

    public Comprador(String email, String passwordHash, String nombreCompleto,
                     String telefono, String carrera, LocalDateTime creadoEn) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.nombreCompleto = nombreCompleto;
        this.telefono = telefono;
        this.carrera = carrera;
        this.creadoEn = creadoEn;
    }

    public void cambiarPassword(String nuevoPasswordHash) {
        this.passwordHash = nuevoPasswordHash;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getNombreCompleto() { return nombreCompleto; }
    public String getTelefono() { return telefono; }
    public String getCarrera() { return carrera; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
