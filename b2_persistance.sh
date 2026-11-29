#!/bin/bash
# Bonus B2 : on arrête l'hôtel ET la base MySQL, on relance les deux, et la réservation est toujours là.
# Avant : MySQL installé, l'hôtel construit (mvn clean package), et les variables d'environnement
#   export MYSQL_USER=tp3
#   export MYSQL_PASSWORD=...        (jamais écrit dans un fichier du dépôt)
# Commandes pour arrêter / relancer MySQL (par défaut le service système) :
ARRET_BASE=${ARRET_BASE:-"sudo systemctl stop mysql"}
DEMARRAGE_BASE=${DEMARRAGE_BASE:-"sudo systemctl start mysql"}

[ -n "$MYSQL_USER" ] && [ -n "$MYSQL_PASSWORD" ] || { echo "Il faut d'abord : export MYSQL_USER=... MYSQL_PASSWORD=..."; exit 1; }
command -v mysqladmin >/dev/null || { echo "mysqladmin introuvable : MySQL (ou MariaDB) n'est pas installé"; exit 1; }
HOTEL="java -jar target/demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=mysql"
SOLEIL='Authorization: Bearer soleil2026'
pkill -f "demo-0.0.1-SNAPSHOT.jar" 2>/dev/null; sleep 1
# le port 8081 doit être libre, sinon on parlerait à un autre hôtel (un mvn spring-boot:run oublié...)
if curl -s -o /dev/null localhost:8081/; then
    echo "Le port 8081 est déjà pris par un autre programme. Arrête-le d'abord (ss -ltnp | grep 8081 pour le trouver)."; exit 1
fi

attendre_hotel() { for i in $(seq 60); do curl -s -o /dev/null localhost:8081/ && return; sleep 1; done; echo "l'hôtel ne démarre pas (voir /tmp/b2-hotel.log)"; exit 1; }
attendre_base() { for i in $(seq 30); do MYSQL_PWD=$MYSQL_PASSWORD mysqladmin -u "$MYSQL_USER" ping >/dev/null 2>&1 && return; sleep 1; done; echo "MySQL ne répond pas"; exit 1; }

echo "=== 1) l'hôtel démarre sur MySQL"
$HOTEL > /tmp/b2-hotel.log 2>&1 &
attendre_hotel

echo; echo "=== 2) on réserve l'offre 2 du 2027-02-01 au 2027-02-03"
ID=$(curl -s -X POST localhost:8081/api/v1/reservations -H "$SOLEIL" -H "Idempotency-Key: b2-$RANDOM" \
     -H 'Content-Type: application/json' \
     -d '{"offreId":2,"nom":"Chanaud","prenom":"Leo","arrivee":"2027-02-01","depart":"2027-02-03"}' \
     | grep -o '"id":"r-[^"]*"' | cut -d'"' -f4)
if [ -z "$ID" ]; then
    echo "La réservation n'a pas été créée. Fin du log de l'hôtel :"; tail -15 /tmp/b2-hotel.log
    pkill -f "demo-0.0.1-SNAPSHOT.jar"; exit 1
fi
echo "réservation créée : $ID"

echo; echo "=== 3) on arrête l'hôtel, puis MySQL"
pkill -f "demo-0.0.1-SNAPSHOT.jar"; sleep 2
eval "$ARRET_BASE"; sleep 2
MYSQL_PWD=$MYSQL_PASSWORD mysqladmin -u "$MYSQL_USER" ping >/dev/null 2>&1 && echo "MySQL tourne encore ?!" || echo "MySQL est arrêté"

echo; echo "=== 4) on relance MySQL, puis l'hôtel"
eval "$DEMARRAGE_BASE"
attendre_base
$HOTEL >> /tmp/b2-hotel.log 2>&1 &
attendre_hotel

echo; echo "=== 5) la réservation $ID est toujours là"
curl -s -i localhost:8081/api/v1/reservations/$ID -H "$SOLEIL" | grep -E "^HTTP|^ETag|\"id\""

echo; echo "=== 6) on l'annule pour pouvoir relancer le script, et on arrête l'hôtel"
curl -s -o /dev/null -w "DELETE -> %{http_code}\n" -X DELETE localhost:8081/api/v1/reservations/$ID -H "$SOLEIL"
pkill -f "demo-0.0.1-SNAPSHOT.jar"
