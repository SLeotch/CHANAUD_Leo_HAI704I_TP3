package fr.umontpellier.hai704i.agence.metier;

/** L'hôtel a bien RÉPONDU, mais il refuse (code 4xx) : c'est une décision, la demande est à corriger. */
public class HotelRefuse extends RuntimeException {
    private final int statut;

    public HotelRefuse(int statut, String raison) {
        super("l'hôtel refuse (" + statut + ") : " + raison);
        this.statut = statut;
    }

    public int statut() { return statut; }
}
