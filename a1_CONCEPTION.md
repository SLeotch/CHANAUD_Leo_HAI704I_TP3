# PARTIE A1.1 -- CONCEPTION DES RESSOURCES 

## Ressources identifiées

Hotel : 

- Collection des offres : On veut les offres qui correspondent à ces critères
- Offre : Un client veut la revoir, la partager, la réserver : il faut pouvoir la désigner
- Photo d'une offre : Image binaire avec son propre type, séparée du JSON
- Reservation : Une fois que le client à réserver, il doit pouvoir consulter sa réservation, l'annuler ou la modifier

Agence : 

- Offre de l'agence : La même idée que l'hôtel, avec le prix de l'agence 
- Réservations de l'agence : Le comparateur réserve via l'agence, qui transmet à l'hôtel

## 2. URI

| Ressource | URI |
|---|---|
| Offres (hôtel) | /api/v1/offres?ville=&arrivee=&depart=&personnes= |
| Offre | /api/v1/offres/{offreId} |
| Photo | /api/v1/offres/{offreId}/photo |
| Réservations (hôtel) | /api/v1/reservations |
| Réservation | /api/v1/reservations/{reservationId} |
| Offres (agence) | /api/v1/offres?ville=&arrivee=&depart=&personnes= |
| Offre (agence) | /api/v1/offres/{hotelId}-{offreId} |
| Réservations (agence) | /api/v1/reservations et /api/v1/reservations/{id} |

Justifications :
- Pluriel : /offres désigne la collection et /offres/42 un élément de cette collection.
- Les critères de recherche vont dans la query string : la recherche reste un GET, elle peut être mise en cache.
- La photo est une sous-ressource, car elle n'existe pas sans son offre.
- La réservation n'est pas sous /offres/{id} : elle vit sa propre vie, par exemple elle reste consultable après la fin de l'offre.
- Côté agence, l'identifiant combine hôtel et offre, car deux hôtels peuvent tous deux avoir une offre n°42.
- Les URI ne contiennent que des noms, jamais de verbes.

## 3. Méthodes, sûreté, idempotence, codes

Tableau fait par IA mais les codes ont été réfléchis par moi selon le CM04 : 

| Ressource | Méthode | Sens | Sûre | Idempotente | Succès | Échecs |
|---|---|---|---|---|---|---|
| /offres | GET | chercher les offres selon les critères | oui | oui | 200 | 400 (critère mal formé, dates inversées), 406 (format demandé non disponible) |
| /offres/{id} | GET | consulter une offre | oui | oui | 200 | 404 (offre inconnue) |
| /offres/{id} | POST, PUT, DELETE | non prévu | – | – | – | 405 avec en-tête Allow: GET |
| /offres/{id}/photo | GET | obtenir l'image | oui | oui | 200, 304 (If-None-Match) | 404, 406 (Accept: application/json) |
| /reservations | POST | créer une réservation (Idempotency-Key obligatoire) | non | non par nature, rendue sûre au rejeu grâce à la clé | 201 + Location ; 200 si la même clé est rejouée | 400 (JSON illisible), 401 + WWW-Authenticate (agence inconnue), 409 (offre déjà réservée), 415 (pas de JSON), 422 (JSON valide mais contenu inacceptable, ou offre inexistante) |
| /reservations/{id} | GET | consulter une réservation | oui | oui | 200 + ETag | 401, 404 |
| /reservations/{id} | PUT | remplacer la réservation (avec If-Match obligatoire) | non | oui | 200 + nouvel ETag | 401, 404, 412 (ETag périmé), 428 (If-Match absent), 422 |
| /reservations/{id} | DELETE | annuler | non | oui (effet) | 204 | 401, 404 (déjà annulée ou inconnue) |
| Agence /offres | GET | offres agrégées, marge incluse | oui | oui | 200 (résultat éventuellement partiel, avec la liste des échecs) | 400, 502 (tous les hôtels ont répondu en erreur), 504 (tous les hôtels ont dépassé le délai) |

Je vais expliquer les choix plus difficiles ici : 
- 400 ou 422 : 400 signifie que le texte reçu n'est pas du JSON lisible, 422 signifie que son contenu est lisible mais innacceptable
- 404 ou 409 : 404 montre que ce qu'on reçoit n'existe pas, 409 on l'utilise par exemple lorsqu'une chambre est prise parce que son état interdit l'action
- 412 ou 409 : 412 signifie que la condition envoyée par le client est fausse, parce que quelqu'un a modifié la réservation entre-temps.
- DELETE Est toujours idempotente
- POST n'est pas idempotente car par exemple deux POST créérait 2 réservations

## 4. Représentations

Je reprends mon TP2 et mes choix de conception :

Offre (hôtel), envoyée au client :
{ "id": 42, "hotel": { "nom": "...", "ville": "Montpellier", "etoiles": 3 },
  "lits": 2, "arrivee": "2026-12-01", "depart": "2026-12-03",
  "prix": { "montant": 180.00, "devise": "EUR" },
  "liens": { "self": "/api/v1/offres/42", "photo": "/api/v1/offres/42/photo" } }
Ne circulent pas : la version JPA, les clés techniques de la base, les octets de l'image.

Réservation (hôtel) :
{ "id": "r-7f3a", "offreId": 42, "client": { "nom": "...", "prenom": "..." },
  "arrivee": "...", "depart": "...", "prix": {...}, "statut": "CONFIRMEE",
  "liens": { "self": "/api/v1/reservations/r-7f3a", "offre": "/api/v1/offres/42" } }
Ne circulent pas : la clé d'idempotence, l'identifiant secret de l'agence, la version (elle sort dans l'en-tête ETag).

Offre (agence) : même forme, avec "id": "hotelA-42" et un prix qui INCLUT la marge.
Ne circulent pas : le prix de base de l'hôtel, la marge, l'URL interne de l'hôtel.
Enveloppe de collection : { "offres": [...], "echecs": [ { "fournisseur": "hotelB", "cause": "DELAI_DEPASSE" } ] }

## 5. Relations 

- Une offre a une photo : elle apparaît comme un lien liens.photo.
- Une réservation porte sur une offre : elle apparaît comme offreId et comme lien liens.offre.
- Une offre de l'agence provient d'une offre d'un hôtel : la relation est encodée dans l'id composite, sans exposer l'URL de l'hôtel.
- Une réservation créée est désignée par l'en-tête Location de la réponse 201.

# PARTIE A1.2 -- CONTRE-MODELE ARGUMENTE

On ne peut pas proposer ça au client car on aurait des soucis de sûreté, un POST ne met pas les résultats en cache et par exemple s'il y a une coupure réseau, personne n'ose le relancer automatiquement. Si la réponse se perd aussi, on peut réserver 2 fois donc pb de rejeu (/annulerReservation ne sait plus si ça a déja été fait). On perd aussi l'adresse de la réservation : impossible de faire un GET dessus, d'utiliser un ETag ou de recevoir un 405 qui explique quoi faire. POST reste le bon choix quand ça n'utilise pas de ressources naturelles et n'a pas d'état consultable par exemple recalculer tous les tarifs ou envoyer un email de confirmation.
