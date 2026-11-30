#!/bin/bash
# Bonus F : lance toute la chaîne (2 hôtels, 2 agences) et le comparateur en mode web, pour la démo.
# Avant : construire les 3 projets (mvn clean package -DskipTests dans chacun).
# Puis ouvrir http://localhost:8090 dans un navigateur. Entrée dans ce terminal = arrêter l'agence evasion
# (pour montrer la défaillance partielle), Entrée une 2e fois = tout arrêter.
# Les logs des serveurs vont dans /tmp/f-*.log

HOTEL=target/demo-0.0.1-SNAPSHOT.jar
AGENCE=agence/target/agence-0.0.1-SNAPSHOT.jar
COMPARATEUR=comparateur/target/comparateur-0.0.1-SNAPSHOT.jar
for jar in $HOTEL $AGENCE $COMPARATEUR; do
    [ -f "$jar" ] || { echo "Il manque $jar : lance  mvn clean package -DskipTests  dans son projet"; exit 1; }
done
pkill -f "demo-0.0.1-SNAPSHOT.jar" 2>/dev/null
pkill -f "agence-0.0.1-SNAPSHOT.jar" 2>/dev/null
pkill -f "comparateur-0.0.1-SNAPSHOT.jar" 2>/dev/null
sleep 1

attendre() { for i in $(seq 60); do curl -s -o /dev/null localhost:$1 && return; sleep 1; done; echo "port $1 ne démarre pas (voir /tmp/f-*.log)"; }

java -jar $HOTEL --spring.profiles.active=memoire > /tmp/f-hotel1.log 2>&1 &
PIDS="$!"
java -jar $HOTEL --spring.profiles.active=memoire --server.port=8082 "--hotel.nom=Hôtel des Arceaux" > /tmp/f-hotel2.log 2>&1 &
PIDS="$PIDS $!"
java -jar $AGENCE > /tmp/f-soleil.log 2>&1 &
PIDS="$PIDS $!"
java -jar $AGENCE --server.port=8086 --agence.nom=AG-EVASION --agence.marge=0.25 --agence.cle=evasion2026 > /tmp/f-evasion.log 2>&1 &
EVASION=$!
java -jar $COMPARATEUR --spring.profiles.active=web > /tmp/f-comparateur.log 2>&1 &
PIDS="$PIDS $!"
for p in 8081 8082 8085 8086 8090; do attendre $p; done

echo "Tout tourne : ouvrir http://localhost:8090"
read -p "Entrée pour arrêter l'agence evasion (défaillance partielle)... "
kill $EVASION
read -p "evasion arrêtée. Entrée pour tout arrêter... "
kill $PIDS 2>/dev/null
echo "Arrêté."
