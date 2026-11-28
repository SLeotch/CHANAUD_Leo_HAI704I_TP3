package fr.umontpellier.hai704i.agence.metier;

/** L'hôtel n'a pas donné de réponse exploitable : ce n'est pas une décision, c'est un incident. */
public class HotelEnPanne extends RuntimeException {

    /** Les trois incidents demandés par la consigne, qui ne se traitent pas pareil. */
    public enum Cause {
        INJOIGNABLE,      // personne ne répond sur ce port (hôtel arrêté) : inutile d'attendre
        DELAI_DEPASSE,    // l'hôtel est là mais trop lent : on pourra réessayer plus tard
        ERREUR_SERVEUR    // l'hôtel a répondu 5xx : il a un bug ou un problème chez lui
    }

    private final Cause cause;

    public HotelEnPanne(Cause cause, String detail) {
        super("hôtel en panne (" + cause + ") : " + detail);
        this.cause = cause;
    }

    public Cause incident() { return cause; }
}
