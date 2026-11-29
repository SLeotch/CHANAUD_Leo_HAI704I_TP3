package fr.umontpellier.hai704i.hotel.depot.jpa;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/** A8 : la 2e réalisation de OffreDepot, en base H2. Utilisée par défaut (sauf avec le profil "memoire"). */
@Repository
@Profile("!memoire & !mysql")
public class OffreDepotJpa implements OffreDepot {

    private final OffreJpaRepository repo;

    public OffreDepotJpa(OffreJpaRepository repo, @Value("${hotel.nom:Hôtel du Peyrou}") String nom) {
        this.repo = repo;
        // base vide (premier lancement) : on la remplit avec les mêmes offres que le dépôt mémoire
        if (repo.count() == 0) {
            LocalDate d = LocalDate.of(2026, 12, 1), f = LocalDate.of(2027, 3, 31);
            repo.save(new OffreEntite(new Offre(1, nom, "Montpellier", 3, 2, d, f, 89.00)));
            repo.save(new OffreEntite(new Offre(2, nom, "Montpellier", 3, 4, d, f, 139.00)));
            repo.save(new OffreEntite(new Offre(3, nom, "Montpellier", 3, 1, d, f, 59.00)));
        }
    }

    @Override public List<Offre> toutes() { return repo.findAll().stream().map(OffreEntite::versDomaine).toList(); }

    @Override public Optional<Offre> parId(long id) { return repo.findById(id).map(OffreEntite::versDomaine); }

    /** Les photos restent des fichiers du classpath : pas besoin de mettre des images en base. */
    @Override
    public Optional<byte[]> photo(long id) {
        try (InputStream in = getClass().getResourceAsStream("/photos/offre-" + id + ".jpg")) {
            return in == null ? Optional.empty() : Optional.of(in.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
