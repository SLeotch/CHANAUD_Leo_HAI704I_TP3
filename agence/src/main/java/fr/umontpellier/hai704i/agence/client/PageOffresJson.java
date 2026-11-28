package fr.umontpellier.hai704i.agence.client;

import java.util.List;

/**
 * La forme du JSON renvoyé par GET /api/v1/offres de l'hôtel (son enveloppe PageVue).
 * On ne déclare que les champs utiles : Jackson ignore les autres (liens, devise...).
 */
record PageOffresJson(List<OffreJson> elements, int total) {
    record OffreJson(long id, String hotel, String ville, int etoiles, int lits, double prixNuit) { }
}
