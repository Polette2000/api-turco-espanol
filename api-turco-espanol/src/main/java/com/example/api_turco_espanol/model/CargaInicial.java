package com.example.api_turco_espanol.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cargas_iniciales")
public class CargaInicial {
    @Id
    @Column(length = 60)
    private String clave;

    protected CargaInicial() {
    }

    public CargaInicial(String clave) {
        this.clave = clave;
    }
}
