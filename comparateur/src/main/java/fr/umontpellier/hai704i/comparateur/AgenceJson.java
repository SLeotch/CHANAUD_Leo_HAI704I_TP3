package fr.umontpellier.hai704i.comparateur;

import java.time.LocalDate;
import java.util.List;

/**
 * La forme du JSON des agences. Ce sont NOS records : on ne réutilise pas ceux de l'agence (projets séparés).
 * Jackson ignore les champs qu'on ne déclare pas.
 */
record RechercheJson(String agence, List<OffreJson> offres, List<EchecJson> echecs) { }
record OffreJson(String id, String hotel, String ville, int etoiles, int lits, double prixNuit) { }
record EchecJson(String hotel, String raison) { }

record DemandeJson(String offre, String nom, String prenom, LocalDate arrivee, LocalDate depart) { }
record ReservationJson(String agence, String id, String hotel, String nom, String prenom,
                       LocalDate arrivee, LocalDate depart, double prixTotal) { }
