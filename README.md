# TP3 HAI704I : services web REST (partie A)

Chanaud Leo. Trois projets Spring Boot séparés, qui ne se parlent qu'en HTTP :

```
comparateur (CLI)  -->  agence(s) :8085, :8086  -->  hôtel(s) :8081, :8082
```

| Projet | Dossier | Rôle |
|---|---|---|
| hôtel | `./` (racine) | API REST de l'hôtel : offres, photo, réservations. Base H2. |
| agence | `agence/` | client des hôtels + API REST pour le comparateur (marge, ids `hotel-a:1`) |
| comparateur | `comparateur/` | la CLI : interroge les agences, classe les offres, réserve |

Structure des sources : chaque projet sépare `api` (contrôleurs et représentations), `service`/`metier` (règles, sans HTTP) et `depot` (hôtel) ou `client` (agence, comparateur : tout le HTTP sortant).

## Prérequis

- JDK 17 ou plus, Maven 3.9 ou plus, `curl` et `nc` (netcat) pour les scripts de test.
- Spring Boot 4.1.2 (Spring Framework 7), Spring Data JPA, H2, RestClient, Jackson, JUnit 5 : tout est téléchargé par Maven.
- Développé avec : *(IDE et version à compléter)* + terminal Linux.

## Construire (dans cet ordre)

```
mvn clean package
(cd agence && mvn clean package)
(cd comparateur && mvn clean package)
```

`mvn clean package` lance aussi les tests automatisés du métier (`ReservationServiceTest`, `AgenceTest`), sans réseau ni base.

## Lancer (dans cet ordre : hôtels, agences, puis comparateur)

```
java -jar target/demo-0.0.1-SNAPSHOT.jar                                                 # hôtel 1 : 8081
java -jar target/demo-0.0.1-SNAPSHOT.jar --server.port=8082 "--hotel.nom=Hôtel des Arceaux"   # hôtel 2 : 8082
java -jar agence/target/agence-0.0.1-SNAPSHOT.jar                                         # AG-SOLEIL : 8085, marge 10 %
java -jar agence/target/agence-0.0.1-SNAPSHOT.jar --server.port=8086 --agence.nom=AG-EVASION --agence.marge=0.25 --agence.cle=evasion2026
java -jar comparateur/target/comparateur-0.0.1-SNAPSHOT.jar                               # la CLI
```

Un hôtel ou une agence de plus = la même commande avec un autre `--server.port`. On arrête un serveur avec Ctrl+C.

## Configuration

| Quoi | Où |
|---|---|
| clés des agences acceptées par l'hôtel | `src/main/resources/application.properties` : `hotel.agences.<clé>=<nom>` |
| hôtels interrogés par une agence | `agence/src/main/resources/application.properties` : `agence.hotels.<nom>=<url>` |
| clé, nom, marge et délai d'une agence | même fichier : `agence.cle`, `agence.nom`, `agence.marge`, `agence.delai-ms` |
| agences interrogées par le comparateur | `comparateur/src/main/resources/application.properties` : `comparateur.agences.<nom>=<url>` |

Tout se surcharge au lancement avec `--propriete=valeur`, sans recompiler. Les clés sont fictives (`soleil2026`, `evasion2026`).

## Base de données

- URL JDBC : `jdbc:h2:file:./donnees/hotel-<port>` (une base par hôtel). Console : `http://localhost:8081/h2-console`, utilisateur `sa`, sans mot de passe.
- Repartir d'une base vide : arrêter les hôtels et supprimer le dossier `donnees/`.
- Jeu de données fictif : au premier lancement, chaque hôtel crée 3 offres à Montpellier (1, 2 et 3 = 2 lits à 89 €, 4 lits à 139 €, 1 lit à 59 €), disponibles du 2026-12-01 au 2027-03-31.
- Pour retrouver l'ancien dépôt en mémoire : `--spring.profiles.active=memoire`.

## La CLI (comparateur)

Menu numéroté : `1` chercher, `2` voir une offre, `3` réserver, `4` renvoyer la dernière réservation avec la même clé (test du rejeu), `5` retrouver une réservation, `0` quitter. Entrée seule = la valeur proposée entre crochets. Dates au format `AAAA-MM-JJ`. On choisit une offre par son numéro dans la dernière liste. `0` ou Ctrl+D pour quitter proprement.

## Tester chaque étape

Lancer les scripts depuis la racine, une fois les projets construits.

| Étape | Comment | Ce qu'on doit voir |
|---|---|---|
| A1 | lire `CONCEPTION.md` | tableau ressources / URI / méthodes / codes |
| A2 | hôtel lancé, puis `curl -i "localhost:8081/api/v1/offres?ville=Montpellier&arrivee=2026-12-10&depart=2026-12-12&personnes=2"`, `curl -i localhost:8081/api/v1/offres/9`, `curl -s -D - -o photo.jpg localhost:8081/api/v1/offres/1/photo` | 200 + enveloppe, 404, image avec `Content-Type`, `Content-Length` et `ETag` |
| A3 | hôtel lancé sur une base vide, puis `./a3_erreurs.sh` | 201 400 400 400 404 404 404 405 406 409 415 422 422, en problem+json |
| A4 | hôtel lancé, puis `java -jar agence/target/agence-0.0.1-SNAPSHOT.jar --cli --spring.main.web-application-type=none` | les offres, ou `PANNE (INJOIGNABLE)` si l'hôtel est arrêté |
| A5 | hôtel lancé, puis `./a5_reservations.sh` | 401 401 400 201 200 409 200 404 428 200 412 204 404 |
| A6 | hôtel 8081 lancé, puis `./a6_pannes.sh` | 200 partiel (hôtel lent + arrêté), 200 partiel (500), 502, 504 |
| A7 | `./a7_chaine.sh` (lance tout seul 2 hôtels et 2 agences) | même chambre à 97,90 € et 111,25 €, rejeu reconnu, agence arrêtée sans tout casser |
| A8 | `mvn test` dans la racine et dans `agence/`, puis `./a8_bout_en_bout.sh` | tests verts ; réservation retrouvée après le redémarrage de l'hôtel |

Les traces obtenues sont dans `docs/releves/`.
