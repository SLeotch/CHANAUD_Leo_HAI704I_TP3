package fr.umontpellier.hai704i.hotel.api.vue;

import java.time.LocalDate;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Ce qui ARRIVE dans le corps d'un POST /api/v1/reservations.
 * Les annotations jakarta.validation décrivent un contenu acceptable : si @Valid échoue -> 422.
 */
public record DemandeReservation(
        @NotNull(message = "est obligatoire") @Positive(message = "doit être positif") Long offreId,
        @NotBlank(message = "est obligatoire") String nom,
        @NotBlank(message = "est obligatoire") String prenom,
        @NotNull(message = "est obligatoire") @FutureOrPresent(message = "ne peut pas être dans le passé") LocalDate arrivee,
        @NotNull(message = "est obligatoire") LocalDate depart) { }
