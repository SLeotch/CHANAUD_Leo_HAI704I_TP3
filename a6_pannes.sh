#!/bin/bash
# A6 : l'agence face à plusieurs hôtels dont certains sont en panne.
# Avant : lancer l'hôtel normal (mvn spring-boot:run, port 8081) et construire l'agence
#         (cd agence && mvn clean package -DskipTests).
# Les "faux hôtels" sont faits avec netcat (nc) : il écoute un port et ne répond rien (= hôtel lent),
# ou il renvoie une réponse 500 toute faite. Un port où rien n'écoute = hôtel arrêté.
# Config de l'agence : hotel-a=8081, hotel-b=8082, hotel-c=8083 (agence/src/main/resources/application.properties)

# --cli : depuis l'A7 l'agence est un serveur, on lui demande ici son ancien mode ligne de commande
AGENCE="java -jar agence/target/agence-0.0.1-SNAPSHOT.jar --cli --spring.main.web-application-type=none"
REPONSE_500='HTTP/1.1 500 Internal Server Error\r\nContent-Length: 0\r\nConnection: close\r\n\r\n'

# Le jar de l'agence doit être celui de l'A6 (sinon il n'interroge qu'un hôtel)
if ! unzip -l agence/target/agence-0.0.1-SNAPSHOT.jar 2>/dev/null | grep -q ResultatRecherche; then
    echo "Reconstruis d'abord l'agence : (cd agence && mvn clean package -DskipTests)"; exit 1
fi

# Coupe les faux hôtels netcat d'un scénario avant de passer au suivant
arreter_faux_hotels() { pkill -f "nc -l 808" 2>/dev/null; sleep 0.5; }
arreter_faux_hotels

echo "=== 1) hotel-a normal, hotel-b LENT, hotel-c ARRÊTÉ"
nc -l 8082 > /dev/null & sleep 0.5
$AGENCE
arreter_faux_hotels

echo; echo "=== 2) hotel-a normal, hotel-b répond 500, hotel-c ARRÊTÉ"
printf "$REPONSE_500" | nc -l 8082 > /dev/null & sleep 0.5
$AGENCE
arreter_faux_hotels

echo; echo "=== 3) plus aucun hôtel debout (hotel-a pointé vers un port vide) : problème en amont"
printf "$REPONSE_500" | nc -l 8082 > /dev/null & sleep 0.5
$AGENCE --agence.hotels.hotel-a=http://localhost:8084
arreter_faux_hotels

echo; echo "=== 4) tous les hôtels trop lents"
nc -l 8082 > /dev/null & nc -l 8083 > /dev/null & nc -l 8084 > /dev/null & sleep 0.5
$AGENCE --agence.hotels.hotel-a=http://localhost:8084
arreter_faux_hotels
