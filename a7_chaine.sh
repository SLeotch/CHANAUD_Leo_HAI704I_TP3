#!/bin/bash
# A7 : la chaîne complète en processus séparés : 2 hôtels, 2 agences, 1 comparateur.
# Avant : construire les 3 projets
#   mvn clean package -DskipTests
#   (cd agence && mvn clean package -DskipTests)
#   (cd comparateur && mvn clean package -DskipTests)
# Les hôtels tournent ici avec le dépôt en mémoire (profil "memoire") : chaque lancement repart de zéro.
# Le comparateur est la CLI de l'A8 : on lui donne ses réponses au clavier avec printf.
# Les logs des serveurs vont dans /tmp/a7-*.log

HOTEL=target/demo-0.0.1-SNAPSHOT.jar
AGENCE=agence/target/agence-0.0.1-SNAPSHOT.jar
COMPARATEUR=comparateur/target/comparateur-0.0.1-SNAPSHOT.jar

# Les 3 jars doivent exister, sinon on dit lequel construire
for jar in $HOTEL $AGENCE $COMPARATEUR; do
    [ -f "$jar" ] || { echo "Il manque $jar : lance  mvn clean package -DskipTests  dans son projet"; exit 1; }
done

# Les ports doivent être libres (un hôtel ou un netcat oublié les bloque)
pkill -f "nc -l 808" 2>/dev/null
pkill -f "demo-0.0.1-SNAPSHOT.jar" 2>/dev/null
pkill -f "agence-0.0.1-SNAPSHOT.jar" 2>/dev/null
sleep 1

attendre() { for i in $(seq 60); do curl -s -o /dev/null localhost:$1 && return; sleep 1; done; echo "port $1 ne démarre pas (voir les logs /tmp/a7-*.log)"; }
# comparer "<ce qu'on tape au clavier>"
comparer() { printf "$1" | java -jar $COMPARATEUR; }

echo "=== Démarrage : 2 hôtels (8081, 8082), 2 agences (8085 marge 10 %, 8086 marge 25 %)"
java -jar $HOTEL --spring.profiles.active=memoire > /tmp/a7-hotel1.log 2>&1 &
PIDS="$!"
java -jar $HOTEL --spring.profiles.active=memoire --server.port=8082 "--hotel.nom=Hôtel des Arceaux" > /tmp/a7-hotel2.log 2>&1 &
PIDS="$PIDS $!"
java -jar $AGENCE > /tmp/a7-soleil.log 2>&1 &
PIDS="$PIDS $!"
java -jar $AGENCE --server.port=8086 --agence.nom=AG-EVASION --agence.marge=0.25 --agence.cle=evasion2026 > /tmp/a7-evasion.log 2>&1 &
EVASION=$!
for p in 8081 8082 8085 8086; do attendre $p; done

echo; echo "=== 1) recherche sur les 2 agences : la même chambre à 2 prix"
comparer '1\n\n\n\n\n0\n'

echo; echo "=== 2) réservation de l'offre n°4 (hotel-b:1 chez evasion), puis rejeu avec la même clé"
comparer '1\n\n\n\n\n3\n4\n\n\n4\n0\n' | grep -oE "(Envoi|Réservation confirmée|Déjà|Échec).*"

echo; echo "=== 3) on arrête l'agence AG-EVASION : le comparateur rend le reste"
kill $EVASION; sleep 1
comparer '1\n\n\n\n\n0\n'

echo; echo "=== Arrêt de tout"
kill $PIDS 2>/dev/null
