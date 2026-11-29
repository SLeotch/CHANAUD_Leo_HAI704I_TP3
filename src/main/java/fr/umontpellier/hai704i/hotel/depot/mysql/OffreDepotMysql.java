package fr.umontpellier.hai704i.hotel.depot.mysql;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.sql.Date;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/**
 * Bonus B : 3e réalisation de OffreDepot, en SQL écrit à la main sur MySQL (JdbcTemplate).
 * Utilisée seulement avec --spring.profiles.active=mysql. Les tables sont créées par schema-mysql.sql.
 */
@Repository
@Profile("mysql")
public class OffreDepotMysql implements OffreDepot {

    private final JdbcTemplate sql;

    /** Une ligne de la table offre -> une Offre du domaine. */
    private static final RowMapper<Offre> LIGNE = (rs, i) -> new Offre(rs.getLong("id"), rs.getString("hotel"),
            rs.getString("ville"), rs.getInt("etoiles"), rs.getInt("lits"),
            rs.getDate("dispo_du").toLocalDate(), rs.getDate("dispo_fin").toLocalDate(), rs.getDouble("prix"));

    public OffreDepotMysql(JdbcTemplate sql, @Value("${hotel.nom:Hôtel du Peyrou}") String nom) {
        this.sql = sql;
        // base vide (premier lancement) : les mêmes 3 offres que les autres dépôts
        if (sql.queryForObject("SELECT COUNT(*) FROM offre", Integer.class) == 0) {
            String insert = "INSERT INTO offre (id, hotel, ville, etoiles, lits, dispo_du, dispo_fin, prix) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            Date d = Date.valueOf("2026-12-01"), f = Date.valueOf("2027-03-31");
            sql.update(insert, 1, nom, "Montpellier", 3, 2, d, f, 89.00);
            sql.update(insert, 2, nom, "Montpellier", 3, 4, d, f, 139.00);
            sql.update(insert, 3, nom, "Montpellier", 3, 1, d, f, 59.00);
        }
    }

    @Override public List<Offre> toutes() { return sql.query("SELECT * FROM offre ORDER BY id", LIGNE); }

    @Override public Optional<Offre> parId(long id) {
        return sql.query("SELECT * FROM offre WHERE id = ?", LIGNE, id).stream().findFirst();
    }

    /** Les photos restent des fichiers du classpath, comme dans les autres dépôts. */
    @Override
    public Optional<byte[]> photo(long id) {
        try (InputStream in = getClass().getResourceAsStream("/photos/offre-" + id + ".jpg")) {
            return in == null ? Optional.empty() : Optional.of(in.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
