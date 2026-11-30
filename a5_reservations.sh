#!/bin/bash
# A5 : création, authentification, rejeu, modification sous condition, annulation.
# Usage : ./a5_reservations.sh [url_de_base]     (l'hôtel doit tourner : mvn spring-boot:run)
# Il travaille sur l'offre 3 en janvier et annule à la fin : on peut le relancer autant qu'on veut.
H=${1:-http://localhost:8081}/api/v1/reservations
JSON='Content-Type: application/json'
SOLEIL='Authorization: Bearer soleil2026'
CORPS='{"offreId":3,"nom":"Chanaud","prenom":"Leo","arrivee":"2027-01-10","depart":"2027-01-12"}'
CLE="cle-$RANDOM"      # une clé d'idempotence neuve à chaque lancement du script
t() { echo; echo "===== $1"; shift; curl -s -i "$@" | grep -v -i '^date:\|^transfer-encoding\|^connection\|^keep-alive'; echo; }

t "401 : sans clé d'agence"            -X POST $H -H "Idempotency-Key: $CLE" -H "$JSON" -d "$CORPS"
t "401 : clé d'agence inconnue"        -X POST $H -H 'Authorization: Bearer nimportequoi' -H "Idempotency-Key: $CLE" -H "$JSON" -d "$CORPS"
t "400 : sans Idempotency-Key"         -X POST $H -H "$SOLEIL" -H "$JSON" -d "$CORPS"
t "201 : création"                     -X POST $H -H "$SOLEIL" -H "Idempotency-Key: $CLE" -H "$JSON" -d "$CORPS"
t "200 : rejeu de la même clé"         -X POST $H -H "$SOLEIL" -H "Idempotency-Key: $CLE" -H "$JSON" -d "$CORPS"

# on récupère l'adresse de la réservation (en-tête Location du rejeu)
URL=$(curl -s -i -X POST $H -H "$SOLEIL" -H "Idempotency-Key: $CLE" -H "$JSON" -d "$CORPS" | grep -i '^location' | cut -d' ' -f2 | tr -d '\r')
t "409 : autre clé, même chambre"      -X POST $H -H "$SOLEIL" -H "Idempotency-Key: $CLE-bis" -H "$JSON" -d "$CORPS"
t "200 : lecture (ETag \"1\")"         -H "$SOLEIL" $URL
t "404 : une autre agence ne la voit pas" -H 'Authorization: Bearer evasion2026' $URL

MODIF='{"offreId":3,"nom":"Chanaud","prenom":"Leo","arrivee":"2027-01-10","depart":"2027-01-13"}'
t "428 : modification sans If-Match"   -X PUT $URL -H "$SOLEIL" -H "$JSON" -d "$MODIF"
t "200 : modification avec le bon ETag" -X PUT $URL -H "$SOLEIL" -H 'If-Match: "1"' -H "$JSON" -d "$MODIF"
t "412 : même modif avec l'ancien ETag" -X PUT $URL -H "$SOLEIL" -H 'If-Match: "1"' -H "$JSON" -d "$MODIF"
t "204 : annulation"                   -X DELETE $URL -H "$SOLEIL"
t "409 : 2e annulation (déjà annulée)" -X DELETE $URL -H "$SOLEIL"
