#!/bin/bash
# Bonus E : les liens d'une réservation dépendent de son état.
# Usage : ./e_hypermedia.sh     (l'hôtel doit tourner sur 8081, l'agence doit être construite)
H=http://localhost:8081/api/v1/reservations
JSON='Content-Type: application/json'
SOLEIL='Authorization: Bearer soleil2026'
CORPS='{"offreId":2,"nom":"Chanaud","prenom":"Leo","arrivee":"2027-02-10","depart":"2027-02-12"}'

echo "=== 1) création : réservation CONFIRMEE, avec les liens modifier et annuler"
URL=$(curl -s -i -X POST $H -H "$SOLEIL" -H "Idempotency-Key: e-$RANDOM" -H "$JSON" -d "$CORPS" | grep -i '^location' | cut -d' ' -f2 | tr -d '\r')
curl -s $URL -H "$SOLEIL"; echo

echo; echo "=== 2) on suit le lien annuler (DELETE) puis on relit : ANNULEE, plus que self et offre"
curl -s -o /dev/null -w "DELETE -> %{http_code}\n" -X DELETE $URL -H "$SOLEIL"
curl -s $URL -H "$SOLEIL"; echo
curl -s -o /dev/null -w "2e DELETE -> %{http_code} (déjà annulée)\n" -X DELETE $URL -H "$SOLEIL"
curl -s -o /dev/null -w "PUT sur une annulée -> %{http_code}\n" -X PUT $URL -H "$SOLEIL" -H 'If-Match: "2"' -H "$JSON" -d "$CORPS"

echo; echo "=== 3) la chambre est de nouveau libre aux mêmes dates"
URL2=$(curl -s -i -X POST $H -H "$SOLEIL" -H "Idempotency-Key: e2-$RANDOM" -H "$JSON" -d "$CORPS" | grep -i '^location' | cut -d' ' -f2 | tr -d '\r')
echo "nouvelle réservation : $URL2"
curl -s -o /dev/null -X DELETE $URL2 -H "$SOLEIL"

echo; echo "=== 4) l'agence annule en suivant les liens, sans construire d'URI"
java -Dstdout.encoding=UTF-8 -jar agence/target/agence-0.0.1-SNAPSHOT.jar --cli --spring.main.web-application-type=none \
     --agence.hotels.hotel-b=http://localhost:1 --agence.hotels.hotel-c=http://localhost:2 \
     --logging.level.root=WARN --spring.main.banner-mode=off \
     Montpellier 2027-02-10 2027-02-12 2 --reserver=2 --hotel=hotel-a --annuler | grep -v "^  \|INFO\|Picked up"
