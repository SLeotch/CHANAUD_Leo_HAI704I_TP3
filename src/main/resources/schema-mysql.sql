-- Bonus B : les tables MySQL (exécuté au démarrage avec le profil mysql, sans effet si elles existent déjà)
CREATE TABLE IF NOT EXISTS offre (
    id        BIGINT PRIMARY KEY,
    hotel     VARCHAR(100) NOT NULL,
    ville     VARCHAR(100) NOT NULL,
    etoiles   INT NOT NULL,
    lits      INT NOT NULL,
    dispo_du  DATE NOT NULL,
    dispo_fin DATE NOT NULL,
    prix      DOUBLE NOT NULL
) DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS reservation (
    id             VARCHAR(20) PRIMARY KEY,
    agence         VARCHAR(50) NOT NULL,
    cle            VARCHAR(100) NOT NULL,
    numero_version INT NOT NULL,
    offre_id       BIGINT NOT NULL,
    nom            VARCHAR(100),
    prenom         VARCHAR(100),
    arrivee        DATE NOT NULL,
    depart         DATE NOT NULL,
    prix_total     DOUBLE NOT NULL,
    annulee        BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (agence, cle)   -- une même clé d'idempotence ne peut pas créer deux réservations
) DEFAULT CHARSET = utf8mb4;
