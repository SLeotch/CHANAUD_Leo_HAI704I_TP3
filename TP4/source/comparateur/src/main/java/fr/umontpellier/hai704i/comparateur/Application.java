package fr.umontpellier.hai704i.comparateur;

/**
 * Point d'entree du COMPARATEUR (un processus, une CLI, sans Spring).
 *
 * Plus tard (etape A6) : lire les adresses des agences, ouvrir un canal par agence,
 * lancer la console, puis fermer les canaux a l'arret.
 *
 * Lancement : java -jar comparateur/target/comparateur-1.0.0.jar localhost:9191 localhost:9192
 */
public class Application {

    public static void main(String[] args) {
        System.out.println("Comparateur : squelette pret. Agences visees : " + String.join(", ", args));
    }
}
