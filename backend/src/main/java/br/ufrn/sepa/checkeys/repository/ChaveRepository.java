package br.ufrn.sepa.checkeys.repository;

import br.ufrn.sepa.checkeys.domain.Chave;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChaveRepository extends JpaRepository<Chave, String> {

    @Query("select c.id from Chave c join c.reservaAtual r where c.status = br.ufrn.sepa.checkeys.domain.StatusChave.EM_USO and r.fim <= :agora")
    List<String> idsComReservaEncerrada(@Param("agora") java.time.Instant agora);

    @EntityGraph(attributePaths = "reservaAtual")
    List<Chave> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "reservaAtual")
    List<Chave> findBySalaId(String salaId);

    @EntityGraph(attributePaths = "reservaAtual")
    Optional<Chave> findByCodigo(String codigo);

    Optional<Chave> findByNfcUid(String nfcUid);

    boolean existsByCodigo(String codigo);

    /** Trava a linha da chave até o fim da transação, para duas leituras simultâneas não retirarem a mesma chave. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Chave c where c.id = :id")
    Optional<Chave> findParaAtualizar(@Param("id") String id);
}
