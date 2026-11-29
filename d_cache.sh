#!/bin/bash
# Bonus D : la photo de l'offre 1, lue une fois (200), puis relue avec la condition If-None-Match (304).
# Avant : l'hôtel lancé sur le port 8081.
URL=http://localhost:8081/api/v1/offres/1/photo
N=50

echo "=== D1) 1re lecture : 200, avec l'image dans le corps"
curl -s -D - -o /dev/null $URL | grep -iE "^HTTP|^etag|^cache-control|^content-type|^content-length"
ETAG=$(curl -s -D - -o /dev/null $URL | grep -i '^etag' | cut -d' ' -f2 | tr -d '\r')

echo; echo "=== D1) même lecture avec If-None-Match: <ETag> : 304, plus de corps"
curl -s -D - -o /dev/null -H "If-None-Match: $ETAG" $URL | grep -iE "^HTTP|^etag|^cache-control|^content-type|^content-length"

echo; echo "=== D2) mesure : octets reçus et temps moyen sur $N requêtes"
mesurer() {   # mesurer "<nom>" <options curl> : taille du corps reçu et temps moyen
    nom=$1; shift
    octets=$(curl -s -o /dev/null -w "%{size_download}" "$@" $URL)
    temps=$(for i in $(seq $N); do curl -s -o /dev/null -w "%{time_total}\n" "$@" $URL; done \
            | awk '{ s += $1 } END { printf "%.2f", s * 1000 / NR }')
    printf "%-28s corps : %6d octets   temps moyen : %s ms\n" "$nom" "$octets" "$temps"
}
mesurer "sans condition (200)"
mesurer "avec If-None-Match (304)" -H "If-None-Match: $ETAG"
