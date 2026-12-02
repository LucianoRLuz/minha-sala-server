package br.senai.minha_sala.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "notebooks")
public class Notebook {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "O número do notebook deve ser informado")
    @Positive(message = "O número do notebook deve ser maior que zero")
    @Column(nullable = false, unique = true)
    private Integer numero;

    @NotNull(message = "O status do notebook deve ser informado")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusNotebook status;
}
