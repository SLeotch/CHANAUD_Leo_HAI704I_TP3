package fr.umontpellier.hai704i.comparateur;

/** L'agence n'a pas pu répondre, ou a refusé. Le message dit pourquoi, en clair (pas de code HTTP à interpréter). */
class AgenceEnEchec extends RuntimeException {
    AgenceEnEchec(String message) { super(message); }
}
