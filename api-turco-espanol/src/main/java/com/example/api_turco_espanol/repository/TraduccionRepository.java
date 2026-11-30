package com.example.api_turco_espanol.repository;

import com.example.api_turco_espanol.model.Categoria;
import com.example.api_turco_espanol.model.Traduccion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TraduccionRepository extends JpaRepository<Traduccion, Long> {
    Optional<Traduccion> findByEspanolNormalizado(String espanolNormalizado);

    boolean existsByEspanolNormalizado(String espanolNormalizado);

    boolean existsByEspanolNormalizadoAndIdNot(String espanolNormalizado, Long id);

    List<Traduccion> findAllByOrderByIdAsc();

    List<Traduccion> findByCategoriaOrderByIdAsc(Categoria categoria);
}
