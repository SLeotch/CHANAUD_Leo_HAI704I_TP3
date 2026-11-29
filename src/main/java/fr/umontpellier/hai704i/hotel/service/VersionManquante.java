package fr.umontpellier.hai704i.hotel.service;

/** Le client veut modifier sans dire sur quelle version il s'appuie (pas de If-Match). Traduit en 428. */
public class VersionManquante extends RuntimeException {
    public VersionManquante() { super("Modification refusée sans en-tête If-Match : relisez la réservation et renvoyez son ETag"); }
}
