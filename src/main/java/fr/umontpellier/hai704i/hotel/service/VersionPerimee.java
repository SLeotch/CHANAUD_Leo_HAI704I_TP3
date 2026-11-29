package fr.umontpellier.hai704i.hotel.service;

/** Le client modifie à partir d'une version qui n'est plus la bonne. Traduit en 412 par l'API. */
public class VersionPerimee extends RuntimeException {
    public VersionPerimee(int attendue, int actuelle) {
        super("La réservation a été modifiée entre-temps (vous aviez la version " + attendue
                + ", elle en est à la version " + actuelle + ") : relisez-la avant de la modifier");
    }
}
