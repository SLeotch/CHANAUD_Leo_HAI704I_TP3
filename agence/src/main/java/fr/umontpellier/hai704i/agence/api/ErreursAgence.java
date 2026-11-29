package fr.umontpellier.hai704i.agence.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import fr.umontpellier.hai704i.agence.metier.HotelEnPanne;
import fr.umontpellier.hai704i.agence.metier.HotelRefuse;
import fr.umontpellier.hai704i.agence.metier.OffreInconnue;

/** Les fautes de l'agence traduites en problem+json pour le comparateur, comme GestionErreurs à l'hôtel (A3). */
@RestControllerAdvice
public class ErreursAgence {

    /** L'hôtel refuse (409, 422...) : on transmet SON code, c'est la demande qui est à corriger. */
    @ExceptionHandler(HotelRefuse.class)
    ProblemDetail refus(HotelRefuse e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.valueOf(e.statut()), e.getMessage());
    }

    /** L'hôtel est en panne : ce n'est pas la faute de l'agence, c'est l'amont (A6) -> 504 ou 502. */
    @ExceptionHandler(HotelEnPanne.class)
    ProblemDetail panne(HotelEnPanne e) {
        HttpStatus s = e.incident() == HotelEnPanne.Cause.DELAI_DEPASSE ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.BAD_GATEWAY;
        return ProblemDetail.forStatusAndDetail(s, e.getMessage());
    }

    @ExceptionHandler(OffreInconnue.class)
    ProblemDetail inconnue(OffreInconnue e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
