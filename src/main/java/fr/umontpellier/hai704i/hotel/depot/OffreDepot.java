package fr.umontpellier.hai704i.hotel.depot;

import java.util.List;
import java.util.Optional;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/** La frontière de persistance : le métier ne voit que ça. */
public interface OffreDepot {
    List<Offre> toutes();
    Optional<Offre> parId(long id);
    /** Les octets JPEG de la photo de la chambre de l'offre, s'il y en a une. */
    Optional<byte[]> photo(long id);
}
