package br.ufrn.sepa.checkeys.repository;

import br.ufrn.sepa.checkeys.domain.Movimentacao;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, String>, JpaSpecificationExecutor<Movimentacao> {

    List<Movimentacao> findAllByOrderByCriadoEmDesc(Limit limit);
}
