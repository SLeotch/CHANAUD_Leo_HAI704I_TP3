package fr.umontpellier.hai704i.hotel.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import fr.umontpellier.hai704i.hotel.ConfigAgences;
import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.depot.ReservationDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** Les règles de la réservation. Ne connaît ni HTTP ni la base. */
@Service
public class ReservationService {

    private final OffreDepot offres;
    private final ReservationDepot reservations;
    private final ConfigAgences config;

    public ReservationService(OffreDepot offres, ReservationDepot reservations, ConfigAgences config) {
        this.offres = offres;
        this.reservations = reservations;
        this.config = config;
    }

    /** Le résultat d'une demande de réservation : la réservation, et si elle vient d'être créée ou si c'est un rejeu. */
    public record Resultat(Reservation reservation, boolean creee) { }

    /** Qui est cette agence ? La clé présentée doit être celle d'une agence partenaire. */
    public String identifier(String cle) {
        if (cle == null || config.agences() == null || !config.agences().containsKey(cle))
            throw new AgenceNonAuthentifiee();
        return config.agences().get(cle);
    }

    /** synchronized : deux demandes simultanées sur la même chambre ne peuvent pas passer toutes les deux. */
    public synchronized Resultat reserver(String agence, String cleIdempotence, long offreId, String nom,
                                          String prenom, LocalDate arrivee, LocalDate depart) {
        // A5.2 : cette agence a déjà envoyé cette clé ? Alors c'est un rejeu : on rend la MÊME réservation.
        Optional<Reservation> deja = reservations.parCle(agence, cleIdempotence);
        if (deja.isPresent()) return new Resultat(deja.get(), false);

        Offre offre = verifier(offreId, arrivee, depart, null);
        Reservation r = new Reservation("r-" + UUID.randomUUID().toString().substring(0, 8), agence,
                cleIdempotence, 1, offreId, nom, prenom, arrivee, depart, prix(offre, arrivee, depart), false);
        reservations.enregistrer(r);
        return new Resultat(r, true);
    }

    /** Une agence ne voit que SES réservations : celle d'une autre agence est « introuvable » pour elle. */
    public Reservation une(String agence, String id) {
        return reservations.parId(id)
                .filter(r -> r.agence().equals(agence))
                .orElseThrow(() -> new ReservationIntrouvable(id));
    }

    /** A5.3 : on ne modifie que si le client s'appuie sur la version actuelle (sinon il écraserait le travail d'un autre). */
    public synchronized Reservation modifier(String agence, String id, Integer versionAttendue, long offreId,
                                             String nom, String prenom, LocalDate arrivee, LocalDate depart) {
        Reservation actuelle = une(agence, id);
        if (actuelle.annulee()) throw new ReservationDejaAnnulee(id);
        if (versionAttendue == null) throw new VersionManquante();
        if (versionAttendue != actuelle.version()) throw new VersionPerimee(versionAttendue, actuelle.version());
        if (offreId != actuelle.offreId())
            throw new DemandeInvalide("On ne change pas d'offre en modifiant : annulez puis réservez l'autre offre");

        Offre offre = verifier(offreId, arrivee, depart, id);
        Reservation modifiee = actuelle.modifiee(nom, prenom, arrivee, depart, prix(offre, arrivee, depart));
        reservations.enregistrer(modifiee);
        return modifiee;
    }

    /**
     * Annuler (bonus E) : la réservation passe à l'état annulé, elle reste consultable mais libère la chambre.
     * La 2e fois, elle est déjà annulée : 409. Même effet (elle est annulée), code différent.
     */
    public synchronized void annuler(String agence, String id) {
        Reservation r = une(agence, id);
        if (r.annulee()) throw new ReservationDejaAnnulee(id);
        reservations.enregistrer(r.annulation());
    }

    /** Les règles communes à la création et à la modification. idIgnore : la réservation qu'on modifie (elle ne se gêne pas elle-même). */
    private Offre verifier(long offreId, LocalDate arrivee, LocalDate depart, String idIgnore) {
        // L'offre est citée DANS le corps : si elle n'existe pas, c'est le contenu qui est mauvais (422), pas l'URI (404).
        Offre offre = offres.parId(offreId)
                .orElseThrow(() -> new DemandeInvalide("L'offre " + offreId + " n'existe pas"));
        if (!depart.isAfter(arrivee))
            throw new DemandeInvalide("La date de départ (" + depart + ") doit être après la date d'arrivée (" + arrivee + ")");
        if (arrivee.isBefore(offre.dispoDu()) || depart.isAfter(offre.dispoFin()))
            throw new DemandeInvalide("L'offre " + offreId + " n'est disponible que du "
                    + offre.dispoDu() + " au " + offre.dispoFin());
        boolean prise = reservations.pourOffre(offreId).stream()
                .anyMatch(r -> !r.annulee() && !r.id().equals(idIgnore) && r.chevauche(arrivee, depart));
        if (prise)
            throw new ChambreDejaReservee("L'offre " + offreId + " est déjà réservée sur une partie du séjour du "
                    + arrivee + " au " + depart);
        return offre;
    }

    private static double prix(Offre offre, LocalDate arrivee, LocalDate depart) {
        return offre.prix() * ChronoUnit.DAYS.between(arrivee, depart);
    }
}
