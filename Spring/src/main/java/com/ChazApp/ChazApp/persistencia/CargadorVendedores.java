package com.ChazApp.ChazApp.persistencia;

import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.Vendedor;
import com.ChazApp.ChazApp.persistencia.repositorio.ChazaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.VendedorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Crea las tres cuentas de demostración si todavía no existen. */
@Component
@Order(20)
public class CargadorVendedores implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CargadorVendedores.class);
    private final ChazaRepository chazaRepository;
    private final VendedorRepository vendedorRepository;
    private final PasswordEncoder passwordEncoder;
    private final String usuarioBurritos;
    private final String passwordBurritos;
    private final String usuarioBowls;
    private final String passwordBowls;
    private final String usuarioSalchipapas;
    private final String passwordSalchipapas;

    public CargadorVendedores(
            ChazaRepository chazaRepository,
            VendedorRepository vendedorRepository,
            PasswordEncoder passwordEncoder,
            @Value("${chazapp.vendedores.burritos.usuario}") String usuarioBurritos,
            @Value("${chazapp.vendedores.burritos.password}") String passwordBurritos,
            @Value("${chazapp.vendedores.bowls.usuario}") String usuarioBowls,
            @Value("${chazapp.vendedores.bowls.password}") String passwordBowls,
            @Value("${chazapp.vendedores.salchipapas.usuario}") String usuarioSalchipapas,
            @Value("${chazapp.vendedores.salchipapas.password}") String passwordSalchipapas) {
        this.chazaRepository = chazaRepository;
        this.vendedorRepository = vendedorRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioBurritos = usuarioBurritos;
        this.passwordBurritos = passwordBurritos;
        this.usuarioBowls = usuarioBowls;
        this.passwordBowls = passwordBowls;
        this.usuarioSalchipapas = usuarioSalchipapas;
        this.passwordSalchipapas = passwordSalchipapas;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        crearSiFalta("Burritos UNAL", usuarioBurritos, passwordBurritos);
        crearSiFalta("BOWLS UNAL", usuarioBowls, passwordBowls);
        crearSiFalta("Salchipapas UNAL", usuarioSalchipapas, passwordSalchipapas);
    }

    private void crearSiFalta(String nombreChaza, String usuario, String password) {
        if (vendedorRepository.findByUsuarioIgnoreCase(usuario).isPresent()) return;
        Chaza chaza = chazaRepository.findByNombreIgnoreCase(nombreChaza)
                .orElseThrow(() -> new IllegalStateException("No existe la chaza inicial: " + nombreChaza));
        vendedorRepository.save(new Vendedor(chaza, usuario, passwordEncoder.encode(password)));
        log.info("Cuenta de vendedor creada para {}.", nombreChaza);
    }
}
