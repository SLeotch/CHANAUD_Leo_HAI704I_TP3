package fr.umontpellier.hai704i.hotel.domaine;

import java.time.LocalDate;

public record Offre (long id, String hotel, String ville, int etoiles, int lits, LocalDate dispoDu, LocalDate dispoFin, double prix) {
    public boolean convient(String ville, LocalDate arrivee, LocalDate depart, Integer personnes){
        if (ville != null && !this.ville.equalsIgnoreCase(ville)) return false;
        if (personnes != null && personnes > lits) return false;
        if (arrivee != null && arrivee.isBefore(dispoDu)) return false;
        if (depart != null && depart.isAfter(dispoFin)) return false;
        return true;
    }
}
