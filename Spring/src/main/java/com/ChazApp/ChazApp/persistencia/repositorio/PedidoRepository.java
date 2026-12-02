package com.ChazApp.ChazApp.persistencia.repositorio;

import com.ChazApp.ChazApp.persistencia.entidad.EstadoPedido;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByChaza_IdAndEstadoInOrderByFechaHoraAsc(Long chazaId, List<EstadoPedido> estados);
    List<Pedido> findByChaza_IdAndEstadoOrderByFechaHoraDesc(Long chazaId, EstadoPedido estado);
    Optional<Pedido> findByTokenSeguimiento(String tokenSeguimiento);
    Optional<Pedido> findByChaza_IdAndPinAndEstado(Long chazaId, String pin, EstadoPedido estado);
    boolean existsByPin(String pin);
}
