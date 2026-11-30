package fr.umontpellier.hai704i.hotel.depot.mysql;

import java.sql.Date;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import fr.umontpellier.hai704i.hotel.depot.ReservationDepot;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** Bonus B : 3e réalisation de ReservationDepot, en SQL sur MySQL. Le métier ne voit aucune différence. */
@Repository
@Profile("mysql")
public class ReservationDepotMysql implements ReservationDepot {

    private final JdbcTemplate sql;

    private static final RowMapper<Reservation> LIGNE = (rs, i) -> new Reservation(rs.getString("id"),
            rs.getString("agence"), rs.getString("cle"), rs.getInt("numero_version"), rs.getLong("offre_id"),
            rs.getString("nom"), rs.getString("prenom"), rs.getDate("arrivee").toLocalDate(),
            rs.getDate("depart").toLocalDate(), rs.getDouble("prix_total"), rs.getBoolean("annulee"));

    public ReservationDepotMysql(JdbcTemplate sql) { this.sql = sql; }

    /** Créer OU remplacer (une modification garde le même id) : REPLACE INTO fait les deux en MySQL. */
    @Override
    public void enregistrer(Reservation r) {
        sql.update("REPLACE INTO reservation (id, agence, cle, numero_version, offre_id, nom, prenom, arrivee, depart, prix_total, annulee) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                r.id(), r.agence(), r.cle(), r.version(), r.offreId(), r.nom(), r.prenom(),
                Date.valueOf(r.arrivee()), Date.valueOf(r.depart()), r.prixTotal(), r.annulee());
    }

    @Override public Optional<Reservation> parId(String id) {
        return sql.query("SELECT * FROM reservation WHERE id = ?", LIGNE, id).stream().findFirst();
    }

    @Override public Optional<Reservation> parCle(String agence, String cle) {
        return sql.query("SELECT * FROM reservation WHERE agence = ? AND cle = ?", LIGNE, agence, cle).stream().findFirst();
    }

    @Override public List<Reservation> pourOffre(long offreId) {
        return sql.query("SELECT * FROM reservation WHERE offre_id = ?", LIGNE, offreId);
    }

    @Override public void supprimer(String id) { sql.update("DELETE FROM reservation WHERE id = ?", id); }
}
