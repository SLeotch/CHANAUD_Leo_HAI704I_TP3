#!/bin/bash
# Bonus C2 : la description OpenAPI dit-elle la vérité ? On compare, pour 3 points d'accès,
# les codes ANNONCÉS dans /v3/api-docs et les codes OBSERVÉS avec curl.
# Avant : l'hôtel lancé sur le port 8081 (base vide de préférence).
H=http://localhost:8081
SOLEIL='Authorization: Bearer soleil2026'
JSON='Content-Type: application/json'
CORPS='{"offreId":3,"nom":"Chanaud","prenom":"Leo","arrivee":"2027-03-01","depart":"2027-03-03"}'

curl -s $H/v3/api-docs > /tmp/api-docs.json || { echo "L'hôtel ne répond pas sur 8081"; exit 1; }
# annonce "<METHODE> <chemin>" -> les codes que la description promet
annonce() { python3 -c "import json,sys; d=json.load(open('/tmp/api-docs.json')); print(' '.join(d['paths']['$2']['$1']['responses'].keys()))"; }
code() { curl -s -o /dev/null -w "%{http_code}" "$@"; }

echo "=== 1) GET /api/v1/offres/{id}"
echo "annoncé : $(annonce get /api/v1/offres/{id})"
echo "observé : 200 -> $(code $H/api/v1/offres/1) | 404 -> $(code $H/api/v1/offres/999) | 400 -> $(code $H/api/v1/offres/abc)"
echo "type d'une erreur : $(curl -s -o /dev/null -w '%{content_type}' $H/api/v1/offres/999)"

echo; echo "=== 2) POST /api/v1/reservations"
echo "annoncé : $(annonce post /api/v1/reservations)"
CLE=c2-$RANDOM
R1=$(curl -s -D - -o /dev/null -X POST $H/api/v1/reservations -H "$SOLEIL" -H "Idempotency-Key: $CLE" -H "$JSON" -d "$CORPS")
echo "observé : 201 -> $(echo "$R1" | head -1 | cut -d' ' -f2) (en-têtes :$(echo "$R1" | grep -iE '^(location|etag):' | cut -d: -f1 | tr '\n' ' '))"
echo "          200 (rejeu) -> $(code -X POST $H/api/v1/reservations -H "$SOLEIL" -H "Idempotency-Key: $CLE" -H "$JSON" -d "$CORPS")"
echo "          400 (sans Idempotency-Key) -> $(code -X POST $H/api/v1/reservations -H "$SOLEIL" -H "$JSON" -d "$CORPS")"
echo "          401 (sans clé d'agence) -> $(code -X POST $H/api/v1/reservations -H "Idempotency-Key: x" -H "$JSON" -d "$CORPS")"
echo "          409 (déjà prise) -> $(code -X POST $H/api/v1/reservations -H "$SOLEIL" -H "Idempotency-Key: autre-$CLE" -H "$JSON" -d "$CORPS")"
echo "          415 (pas du JSON) -> $(code -X POST $H/api/v1/reservations -H "$SOLEIL" -H "Idempotency-Key: y" -H 'Content-Type: text/plain' -d 'bonjour')"
echo "          422 (offre 99) -> $(code -X POST $H/api/v1/reservations -H "$SOLEIL" -H "Idempotency-Key: z-$CLE" -H "$JSON" -d '{"offreId":99,"nom":"A","prenom":"B","arrivee":"2027-03-01","depart":"2027-03-03"}')"
ID=$(echo "$R1" | grep -i '^location' | tr -d '\r' | sed 's|.*/||')

echo; echo "=== 3) DELETE /api/v1/reservations/{id}"
echo "annoncé : $(annonce delete /api/v1/reservations/{id})"
echo "observé : 401 -> $(code -X DELETE $H/api/v1/reservations/$ID) | 204 -> $(code -X DELETE $H/api/v1/reservations/$ID -H "$SOLEIL") | 409 (déjà annulée) -> $(code -X DELETE $H/api/v1/reservations/$ID -H "$SOLEIL")"
