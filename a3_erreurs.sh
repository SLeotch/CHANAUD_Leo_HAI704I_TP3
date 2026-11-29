#!/bin/bash
# A3 : provoque chaque code d'erreur prévu en A1. Usage : ./a3_erreurs.sh [url_de_base]
# (le serveur doit tourner : ./mvnw spring-boot:run)
H=${1:-http://localhost:8081}/api/v1
JSON='Content-Type: application/json'
# Depuis A5 : il faut se présenter (clé de l'agence) et donner une clé d'idempotence pour réserver
AUTH='Authorization: Bearer soleil2026'
t() { echo; echo "===== $1"; shift; curl -s -i "$@" | grep -v -i '^date:\|^transfer-encoding\|^connection\|^keep-alive'; echo; }

t "201 : création + Location"     -X POST $H/reservations -H "$AUTH" -H "Idempotency-Key: a3-$RANDOM" -H "$JSON" -d '{"offreId":1,"nom":"Chanaud","prenom":"Leo","arrivee":"2026-12-10","depart":"2026-12-12"}'
t "400 : dates inversées (GET)"   "$H/offres?arrivee=2026-12-12&depart=2026-12-10"
t "400 : date mal formée (GET)"   "$H/offres?arrivee=pasunedate"
t "400 : JSON illisible (POST)"   -X POST $H/reservations -H "$AUTH" -H "Idempotency-Key: a3-$RANDOM" -H "$JSON" -d '{"offreId": 1, "nom": '
t "404 : offre inconnue"          $H/offres/99
t "404 : réservation inconnue"    -H "$AUTH" $H/reservations/r-inconnue
t "404 : URL inconnue"            $H/chambres
t "405 : DELETE sur une offre"    -X DELETE $H/offres/1
t "406 : photo demandée en JSON"  -H 'Accept: application/json' $H/offres/1/photo
t "409 : chambre déjà prise"      -X POST $H/reservations -H "$AUTH" -H "Idempotency-Key: a3-$RANDOM" -H "$JSON" -d '{"offreId":1,"nom":"Dupont","prenom":"Marie","arrivee":"2026-12-11","depart":"2026-12-13"}'
t "415 : corps en texte brut"     -X POST $H/reservations -H "$AUTH" -H "Idempotency-Key: a3-$RANDOM" -H 'Content-Type: text/plain' -d 'je veux une chambre'
t "422 : champs manquants"        -X POST $H/reservations -H "$AUTH" -H "Idempotency-Key: a3-$RANDOM" -H "$JSON" -d '{"offreId":1,"nom":"","arrivee":"2026-12-10"}'
t "422 : offre inexistante"       -X POST $H/reservations -H "$AUTH" -H "Idempotency-Key: a3-$RANDOM" -H "$JSON" -d '{"offreId":99,"nom":"Chanaud","prenom":"Leo","arrivee":"2026-12-10","depart":"2026-12-12"}'
