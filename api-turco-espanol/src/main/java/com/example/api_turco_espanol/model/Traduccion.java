package com.example.api_turco_espanol.model;

import com.example.api_turco_espanol.util.TextoEspanol;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "traducciones",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_traducciones_espanol_normalizado", columnNames = "espanol_normalizado"
    ),
    check = @CheckConstraint(name = "ck_traducciones_textos",
        constraint = "trim(espanol) <> '' and trim(turco) <> '' and trim(espanol_normalizado) <> ''")
)
public class Traduccion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String espanol;

    @Column(name = "espanol_normalizado", nullable = false, length = 480)
    private String espanolNormalizado;

    @Column(nullable = false, length = 160)
    private String turco;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Categoria categoria;

    protected Traduccion() {
    }

    public Traduccion(String espanol, String turco, Categoria categoria) {
        actualizar(espanol, turco, categoria);
    }

    public void actualizar(String espanol, String turco, Categoria categoria) {
        this.espanol = TextoEspanol.limpiarEspacios(espanol);
        this.espanolNormalizado = TextoEspanol.normalizar(this.espanol);
        this.turco = turco.strip();
        this.categoria = categoria;
    }

    public Long getId() {
        return id;
    }

    public String getEspanol() {
        return espanol;
    }

    public String getEspanolNormalizado() {
        return espanolNormalizado;
    }

    public String getTurco() {
        return turco;
    }

    public Categoria getCategoria() {
        return categoria;
    }
}
