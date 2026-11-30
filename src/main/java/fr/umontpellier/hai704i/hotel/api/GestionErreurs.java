package fr.umontpellier.hai704i.hotel.api;

import java.net.URI;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import fr.umontpellier.hai704i.hotel.service.*;

/**
 * LE seul endroit qui traduit les fautes en réponses HTTP, au format RFC 9457 (application/problem+json).
 *  - nos fautes métier : un @ExceptionHandler chacune ;
 *  - les fautes que Spring détecte lui-même (JSON illisible, 405, 415, 406, URL inconnue...) :
 *    héritées de ResponseEntityExceptionHandler, qui les rend déjà en ProblemDetail.
 */
@RestControllerAdvice
public class GestionErreurs extends ResponseEntityExceptionHandler {

    private static final String BASE = "https://hai704i.umontpellier.fr/probleme/";

    private static ResponseEntity<Object> probleme(HttpStatus statut, String type, String titre, String detail) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(statut, detail);
        p.setType(URI.create(BASE + type));
        p.setTitle(titre);
        // Type forcé : sur /photo (produces image/jpeg), Spring ne saurait pas sinon écrire l'erreur.
        return ResponseEntity.status(statut).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(p);
    }

    // ---- 401 : l'agence ne s'est pas (ou mal) présentée ----
    @ExceptionHandler(AgenceNonAuthentifiee.class)
    ResponseEntity<Object> nonAuthentifiee(AgenceNonAuthentifiee e) {
        ResponseEntity<Object> r = probleme(HttpStatus.UNAUTHORIZED, "agence-non-authentifiee", "Agence non authentifiée", e.getMessage());
        // La norme HTTP exige, avec un 401, l'en-tête qui dit COMMENT s'authentifier
        return ResponseEntity.status(r.getStatusCode()).headers(r.getHeaders())
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer realm=\"hotel\"").body(r.getBody());
    }

    // ---- 412 : la condition If-Match envoyée par le client est fausse (quelqu'un a modifié entre-temps) ----
    @ExceptionHandler(VersionPerimee.class)
    ResponseEntity<Object> perimee(VersionPerimee e) {
        return probleme(HttpStatus.PRECONDITION_FAILED, "version-perimee", "Précondition non satisfaite", e.getMessage());
    }

    // ---- 428 : modification sans If-Match ----
    @ExceptionHandler(VersionManquante.class)
    ResponseEntity<Object> manquante(VersionManquante e) {
        return probleme(HttpStatus.PRECONDITION_REQUIRED, "if-match-obligatoire", "Précondition requise", e.getMessage());
    }

    // ---- 400 : la requête elle-même est incohérente (critères de recherche) ----
    @ExceptionHandler(CriteresInvalides.class)
    ResponseEntity<Object> criteres(CriteresInvalides e) {
        return probleme(HttpStatus.BAD_REQUEST, "criteres-invalides", "Critères de recherche invalides", e.getMessage());
    }

    // ---- 404 : ce qu'on désigne par l'URI n'existe pas ----
    @ExceptionHandler(OffreIntrouvable.class)
    ResponseEntity<Object> offre(OffreIntrouvable e) {
        return probleme(HttpStatus.NOT_FOUND, "offre-inconnue", "Offre inconnue", e.getMessage());
    }

    @ExceptionHandler(PhotoIntrouvable.class)
    ResponseEntity<Object> photo(PhotoIntrouvable e) {
        return probleme(HttpStatus.NOT_FOUND, "photo-inconnue", "Photo inconnue", e.getMessage());
    }

    @ExceptionHandler(ReservationIntrouvable.class)
    ResponseEntity<Object> reservation(ReservationIntrouvable e) {
        return probleme(HttpStatus.NOT_FOUND, "reservation-inconnue", "Réservation inconnue", e.getMessage());
    }

    // ---- 409 : la ressource existe, mais son état actuel interdit l'action ----
    @ExceptionHandler(ChambreDejaReservee.class)
    ResponseEntity<Object> conflit(ChambreDejaReservee e) {
        return probleme(HttpStatus.CONFLICT, "chambre-deja-reservee", "Conflit avec l'état courant", e.getMessage());
    }

    @ExceptionHandler(ReservationDejaAnnulee.class)
    ResponseEntity<Object> dejaAnnulee(ReservationDejaAnnulee e) {
        return probleme(HttpStatus.CONFLICT, "reservation-annulee", "Conflit avec l'état courant", e.getMessage());
    }

    // ---- 422 : JSON bien formé, mais contenu inacceptable (règle métier) ----
    @ExceptionHandler(DemandeInvalide.class)
    ResponseEntity<Object> demande(DemandeInvalide e) {
        return probleme(HttpStatus.UNPROCESSABLE_CONTENT, "demande-invalide", "Demande invalide", e.getMessage());
    }

    // ---- 422 : JSON bien formé, mais un champ ne respecte pas les annotations de DemandeReservation ----
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders entetes, HttpStatusCode statut, WebRequest requete) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " " + f.getDefaultMessage())
                .sorted()
                .reduce((a, b) -> a + " ; " + b)
                .orElse("demande invalide");
        return probleme(HttpStatus.UNPROCESSABLE_CONTENT, "demande-invalide", "Demande invalide", detail);
    }

    // ---- 400 : le corps n'est même pas du JSON lisible (ou un champ n'a pas le bon format) ----
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e,
            HttpHeaders entetes, HttpStatusCode statut, WebRequest requete) {
        return probleme(HttpStatus.BAD_REQUEST, "corps-illisible", "Corps illisible",
                "Le corps de la requête n'est pas du JSON lisible (accolade manquante, virgule en trop, date mal écrite...)");
    }

    // ---- 400 : un paramètre de l'URL n'a pas le bon type (ex. arrivee=pasunedate) ----
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException e,
            HttpHeaders entetes, HttpStatusCode statut, WebRequest requete) {
        String nom = e.getPropertyName() != null ? e.getPropertyName() : "un paramètre";
        return probleme(HttpStatus.BAD_REQUEST, "parametre-mal-forme", "Paramètre mal formé",
                "La valeur '" + e.getValue() + "' n'est pas valide pour " + nom
                        + " (format attendu pour une date : AAAA-MM-JJ)");
    }

    /**
     * Toutes les fautes détectées par Spring (404 URL inconnue, 405, 406, 415...)
     * passent ici. Spring a déjà construit un ProblemDetail, mais sans type :
     * on lui donne un type à nous, pour que CHAQUE erreur ait un type exploitable.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object corps, HttpHeaders entetes,
            HttpStatusCode statut, WebRequest requete) {
        // Spring 7 passe souvent corps = null : le ProblemDetail est alors porté par l'exception elle-même.
        if (corps == null && e instanceof ErrorResponse reponse) corps = reponse.getBody();
        if (corps instanceof ProblemDetail p && (p.getType() == null || URI.create("about:blank").equals(p.getType()))) {
            HttpStatus s = HttpStatus.resolve(statut.value());
            String nom = (s != null ? s.name() : "erreur-" + statut.value()).toLowerCase().replace('_', '-');
            p.setType(URI.create(BASE + nom));
        }
        return super.handleExceptionInternal(e, corps, entetes, statut, requete);
    }
}
