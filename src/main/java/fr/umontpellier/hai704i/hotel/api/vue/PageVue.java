package fr.umontpellier.hai704i.hotel.api.vue;

import java.util.List;
import java.util.Map;

/** L'enveloppe de collection : de la place pour la pagination et les liens. */
public record PageVue<T>(List<T> elements, int total, Map<String, String> liens) { }
