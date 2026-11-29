package br.com.unicatolica.odontologia_api.repository;

import br.com.unicatolica.odontologia_api.model.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.List;

// @Repository: Indica ao Spring Boot que esta interface e responsavel pela comunicacao direta com o banco de dados
@Repository
public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    // Busca um paciente no banco de dados pelo CPF
    Optional<Paciente> findByCpf(String cpf);

    // Busca um paciente pelo numero do prontuario
    Optional<Paciente> findByNumeroProntuario(String numeroProntuario);

    @Query("select p from Paciente p where (:cpf <> '' and substring(p.cpf, 1, length(:cpf)) = :cpf) or substring(p.numeroProntuario, 1, length(:termo)) = :termo order by p.nomeCompleto, p.id")
    List<Paciente> buscarPrefixoTriagem(@Param("cpf") String cpf, @Param("termo") String termo);

    // Verifica se ja existe um paciente cadastrado com o CPF informado (retorna true ou false)
    boolean existsByCpf(String cpf);

    // Verifica se ja existe um paciente cadastrado com o numero de prontuario informado
    boolean existsByNumeroProntuario(String numeroProntuario);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Paciente p where p.id = :id")
    Optional<Paciente> buscarPorIdParaAtualizacao(@Param("id") Long id);
}
