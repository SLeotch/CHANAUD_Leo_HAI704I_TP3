#!/bin/bash
# A8 : la chaîne de bout en bout avec la base H2, et la persistance après un redémarrage de l'hôtel.
# Avant : construire les 3 projets (voir README.md). Les logs vont dans /tmp/a8-*.log
# Attention : le script repart d'une base vide (il supprime le dossier donnees/).

HOTEL=target/demo-0.0.1-SNAPSHOT.jar
AGENCE=agence/target/agence-0.0.1-SNAPSHOT.jar
COMPARATEUR=comparateur/target/comparateur-0.0.1-SNAPSHOT.jar
for jar in $HOTEL $AGENCE $COMPARATEUR; do
    [ -f "$jar" ] || { echo "Il manque $jar : lance  mvn clean package -DskipTests  dans son projet"; exit 1; }
done
pkill -f "nc -l 808" 2>/dev/null; pkill -f "demo-0.0.1-SNAPSHOT.jar" 2>/dev/null; pkill -f "agence-0.0.1-SNAPSHOT.jar" 2>/dev/null
sleep 1
rm -rf donnees

attendre() { for i in $(seq 60); do curl -s -o /dev/null localhost:$1 && return; sleep 1; done; echo "port $1 ne démarre pas"; }
comparer() { printf "$1" | java -jar $COMPARATEUR; }
hotel_b() { java -jar $HOTEL --server.port=8082 "--hotel.nom=Hôtel des Arceaux" >> /tmp/a8-hotel2.log 2>&1 & HOTEL_B=$!; }

echo "=== Démarrage : 2 hôtels (base H2 dans donnees/), puis 2 agences"
java -jar $HOTEL > /tmp/a8-hotel1.log 2>&1 &
PIDS="$!"
hotel_b
attendre 8081; attendre 8082
java -jar $AGENCE > /tmp/a8-soleil.log 2>&1 &
PIDS="$PIDS $!"
java -jar $AGENCE --server.port=8086 --agence.nom=AG-EVASION --agence.marge=0.25 --agence.cle=evasion2026 > /tmp/a8-evasion.log 2>&1 &
PIDS="$PIDS $!"
attendre 8085; attendre 8086

echo; echo "=== 1) parcours dans la CLI : recherche, détail de l'offre 4, réservation, rejeu, puis on la retrouve"
comparer '1\n\n\n\n\n2\n4\n3\n4\n\n\n4\n5\n\n\n0\n' | tee /tmp/a8-cli.txt
REF=$(grep -o "confirmée : [^ ]*" /tmp/a8-cli.txt | head -1 | cut -d' ' -f3)

echo; echo "=== 2) on arrête l'hôtel des Arceaux et on le relance"
kill $HOTEL_B; sleep 2
hotel_b
attendre 8082

echo; echo "=== 3) la réservation $REF est toujours là (lue depuis la base H2)"
comparer "5\nevasion\n$REF\n0\n" | grep -oE "(Réservation hotel|  au nom de).*"

echo; echo "=== Arrêt de tout"
kill $PIDS $HOTEL_B 2>/dev/null
