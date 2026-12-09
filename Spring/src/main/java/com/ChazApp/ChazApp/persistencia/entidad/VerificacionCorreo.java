package com.ChazApp.ChazApp.persistencia.entidad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

/**
 * PIN temporal de verificación de correo durante el registro del comprador.
 * El PIN se almacena hasheado (nunca en texto plano) y expira tras unos minutos.
 */
@Entity
@Table(name = "verificaciones_correo")
public class VerificacionCorreo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String email;

    @Column(name = "pin_hash", nullable = false, length = 100)
    private String pinHash;

    @Column(name = "expira_en", nullable = false)
    private LocalDateTime expiraEn;

    @Column(nullable = false)
    private int intentos;

    @Column(nullable = false)
    private boolean verificado;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Version
    private Long version;

    protected VerificacionCorreo() {
        // Requerido por JPA
    }

    public VerificacionCorreo(String email, String pinHash, LocalDateTime expiraEn, LocalDateTime creadoEn) {
        this.email = email;
        this.pinHash = pinHash;
        this.expiraEn = expiraEn;
        this.creadoEn = creadoEn;
        this.intentos = 0;
        this.verificado = false;
    }

    /** Reutiliza el registro para un reenvío de PIN. */
    public void renovar(String pinHash, LocalDateTime expiraEn, LocalDateTime ahora) {
        this.pinHash = pinHash;
        this.expiraEn = expiraEn;
        this.creadoEn = ahora;
        this.intentos = 0;
        this.verificado = false;
    }

    public boolean estaExpirado(LocalDateTime ahora) {
        return expiraEn.isBefore(ahora);
    }

    public void registrarIntentoFallido() {
        intentos++;
    }

    public void marcarVerificado() {
        this.verificado = true;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPinHash() { return pinHash; }
    public LocalDateTime getExpiraEn() { return expiraEn; }
    public int getIntentos() { return intentos; }
    public boolean isVerificado() { return verificado; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
