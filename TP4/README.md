# TP 4 : Services gRPC (architecture du projet)

Ce dossier reprend la **structure d'archive demandée par le sujet** (§ 4, « Dépôt et date limite »).
Pour l'instant, c'est seulement le **squelette** : les dossiers, les fichiers Maven et trois petits
programmes qui démarrent. Il n'y a encore aucun code métier.

```
TP4/
├── README.md            ← ce fichier (deviendra README.pdf)
├── liens.txt            ← lien du dépôt Git et de la vidéo
├── releves/             ← captures Postman des étapes A0, A3, A4, A7
├── video/               ← demonstration.mp4 (ou un lien)
└── source/              ← tout le code, un seul projet Maven à 4 modules
    ├── pom.xml          ← le projet PARENT (versions + liste des modules)
    ├── contrats/        ← les fichiers .proto (le « contrat » partagé)
    ├── hotel/           ← un hôtel = un serveur gRPC
    ├── agence/          ← une agence = serveur gRPC ET cliente des hôtels
    └── comparateur/     ← le client final, avec une CLI
```

`Compte-Rendu.pdf` et `README.pdf` s'ajoutent à la racine au moment du rendu. Les `*.pdf` sont
ignorés par Git (voir `.gitignore`).

---

## L'idée en une image

```
 comparateur  ==flux==>  agence(s)  --unaire-->  hôtel(s)
  (client)              (serveur ET            (serveur)
                         client)
```

Chaque flèche est un **appel gRPC entre deux programmes différents** (deux processus). Chaque niveau
ne parle qu'au niveau juste en dessous : le comparateur ne connaît pas les hôtels.

Une analogie simple : le **contrat** (`.proto`) est comme le **menu d'un restaurant**. Le cuisinier
(le serveur gRPC) et le client lisent le même menu. Ils n'ont pas besoin de connaître la cuisine de
l'autre, seulement le menu.

---

## Rôle de chaque dossier

### `source/pom.xml` : le projet parent

C'est lui qu'on construit (`mvn clean package` depuis `source/`). Il :
- liste les 4 modules et les construit **dans le bon ordre** (d'abord `contrats`, car les autres en
  dépendent) ;
- hérite de **Spring Boot 4.1.3**, qui fixe toutes les versions : Java 17, grpc-java 1.84.1,
  Protobuf 4.36.2, `protobuf-maven-plugin` 5.1.12. On n'écrit donc **aucun numéro de version**
  dans les modules.

### `source/contrats/` : le contrat partagé

```
contrats/src/main/proto/hai704i/
├── hotel/v1/hotel.proto     ← ce que l'hôtel offre aux agences       (étape A1)
└── agence/v1/agence.proto   ← ce que l'agence offre au comparateur   (étape A5)
```

- On n'y écrit **que des `.proto`**, jamais de Java.
- À chaque construction, Maven lance `protoc`, qui **engendre** les classes Java dans
  `contrats/target/generated-sources/protobuf/` (par exemple `ServiceHotelGrpc.java`).
- Ces classes engendrées : **on ne les modifie jamais, on ne les versionne jamais** (`target/` est
  dans `.gitignore`). Si on les supprime, `mvn package` les refait.
- `v1` dans le chemin : c'est la version du contrat. Une `v2` pourra exister plus tard sans casser
  les anciens clients (étape A7).

Pourquoi un module à part ? Pour que l'hôtel, l'agence et le comparateur **partagent le contrat sans
partager de code serveur**. C'est une exigence du sujet : « les projets ne partagent que des contrats ».

### `source/hotel/` : un hôtel

Serveur gRPC avec Spring Boot et le démarreur officiel `spring-boot-starter-grpc-server`, plus
Spring Data JPA et H2 pour les réservations.

```
hotel/src/main/java/fr/umontpellier/hai704i/hotel/
├── Application.java   ← le main : démarre le serveur gRPC
├── grpc/              ← la porte d'entrée réseau : message gRPC ↔ objets Java, statuts
│   └── ServiceHotelGrpcImpl.java   (hérite de la classe engendrée, vide pour l'instant)
├── service/           ← le métier : recherche, tarif de l'agence, réservation sans doublon
├── domaine/           ← les objets : Hotel, Chambre, Offre, Reservation…
└── depot/             ← l'enregistrement des réservations (JPA / H2)
hotel/src/main/resources/application.properties   ← port, base H2, agences partenaires
```

On sépare `grpc/` du `service/` pour que le métier ne dépende pas de gRPC : le même métier pourrait
servir en REST (TP 3) ou en SOAP. Si le TP 3 fonctionne, son domaine, son service et ses dépôts
peuvent être recopiés dans `domaine/`, `service/` et `depot/`.

### `source/agence/` : une agence

Elle a **deux casquettes** :

```
agence/src/main/java/fr/umontpellier/hai704i/agence/
├── Application.java   ← le main : démarre le serveur gRPC de l'agence
├── grpc/              ← SERVEUR : le service que le comparateur appelle (flux d'offres)
│   └── ServiceAgenceGrpcImpl.java   (hérite de la classe engendrée, vide pour l'instant)
├── clienthotel/       ← CLIENT : un canal par hôtel, deadlines, traduction des statuts
└── service/           ← le métier : interroger les hôtels, rassembler les offres
agence/src/main/resources/application.properties  ← port, liste des hôtels, identité et secret
```

L'agence dépend de `contrats`, **jamais** du module `hotel`.

### `source/comparateur/` : le comparateur

Java simple, **sans Spring**. C'est le programme que l'utilisateur lance pour chercher et réserver.

```
comparateur/src/main/java/fr/umontpellier/hai704i/comparateur/
├── Application.java   ← le main (pour l'instant, il affiche juste les agences visées)
├── console/           ← la CLI : menus et affichage, sans aucun objet gRPC
└── clientagence/      ← la couche gRPC : un canal par agence, lecture du flux d'offres
```

### `releves/`, `video/`, `liens.txt`

Ce sont les autres livrables de l'archive : captures Postman commentées, vidéo de démonstration, et
liens (dépôt Git, vidéo).

### Les fichiers `package-info.java`

Git ne garde pas les dossiers vides. Chaque dossier encore vide contient donc un `package-info.java`
qui fait deux choses : il garde le dossier dans Git, et il explique en une phrase son rôle.

---

## Ports retenus

| Processus   | Port par défaut | Un deuxième, sans recompiler                      |
|-------------|-----------------|---------------------------------------------------|
| hôtel       | 9091            | `--spring.grpc.server.port=9092`, puis 9093…      |
| agence      | 9191            | `--spring.grpc.server.port=9192`                  |
| comparateur | (aucun, client) | reçoit les adresses des agences en arguments      |

---

## Construire et lancer (ce qui marche déjà)

Prérequis : JDK 17 ou plus, Maven 3.9 ou plus, une connexion réseau pour la première construction.

```bash
cd TP4/source
mvn clean package                       # engendre le code des .proto puis construit les 4 JAR

java -jar hotel/target/hotel-1.0.0.jar                 # terminal 1 : hôtel sur 9091
java -jar agence/target/agence-1.0.0.jar               # terminal 2 : agence sur 9191
java -jar comparateur/target/comparateur-1.0.0.jar localhost:9191   # terminal 3
```

Ce que l'on peut déjà observer :
- au démarrage, l'hôtel écrit `Registered gRPC service: hai704i.hotel.v1.ServiceHotel` ;
- dans Postman, une requête gRPC vers `localhost:9091` avec la **réflexion** montre le service
  `hai704i.hotel.v1.ServiceHotel` (sans méthode pour l'instant) ;
- le comparateur affiche `Comparateur : squelette pret. Agences visees : localhost:9191`.

Repartir d'une base vide : arrêter l'hôtel et supprimer le dossier `donnees/` créé à côté.

---

## Prochaines étapes

1. **A1** : écrire les messages et les `rpc` dans `hotel.proto`.
2. **A2** : implémenter `ServiceHotelGrpcImpl` (recherche, consultation, photo).
3. **A3** : métadonnées de l'agence, tarif partenaire, réservation rejouable (JPA/H2).
4. **A4 à A6** : l'agence cliente des hôtels, son flux, puis le comparateur et sa CLI.
