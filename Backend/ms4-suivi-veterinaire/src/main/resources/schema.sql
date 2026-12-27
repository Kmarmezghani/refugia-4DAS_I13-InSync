CREATE TABLE IF NOT EXISTS evenement_veterinaire (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_type VARCHAR(64) NOT NULL,
    enveloppe LONGTEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS annulation_soin (
    type_soin VARCHAR(20) NOT NULL,
    soin_id BIGINT NOT NULL,
    auteur VARCHAR(255) NOT NULL,
    motif VARCHAR(500) NOT NULL,
    annule_le TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (type_soin, soin_id)
);

CREATE TABLE IF NOT EXISTS dossier_medical (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    animal_id BIGINT NOT NULL UNIQUE,
    numero_dossier VARCHAR(255) NOT NULL,
    date_ouverture DATE NOT NULL,
    notes_generales TEXT
);

CREATE TABLE IF NOT EXISTS consultation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dossier_id BIGINT NOT NULL,
    FOREIGN KEY (dossier_id) REFERENCES dossier_medical(id),
    date_consultation DATE NOT NULL,
    motif TEXT NOT NULL,
    diagnostic TEXT,
    poids DOUBLE PRECISION,
    temperature DOUBLE PRECISION,
    remarques TEXT,
    INDEX idx_consultation_historique (dossier_id, date_consultation DESC, id DESC)
);

CREATE TABLE IF NOT EXISTS vaccination (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dossier_id BIGINT NOT NULL,
    FOREIGN KEY (dossier_id) REFERENCES dossier_medical(id),
    vaccin TEXT NOT NULL,
    date_vaccination DATE NOT NULL,
    date_rappel DATE,
    CHECK (date_rappel >= date_vaccination),
    rappel_publie BIT(1) NOT NULL DEFAULT FALSE,
    statut VARCHAR(255) NOT NULL CHECK (statut IN ('A_JOUR', 'A_RAPPELER', 'EN_RETARD')),
    INDEX idx_vaccination_historique (dossier_id, date_vaccination DESC, id DESC),
    INDEX idx_vaccination_rappel (date_rappel, id)
);

CREATE TABLE IF NOT EXISTS responsable_rappel (
    vaccination_id BIGINT PRIMARY KEY,
    responsable_id VARCHAR(255) NOT NULL,
    FOREIGN KEY (vaccination_id) REFERENCES vaccination(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS rappel_en_attente (
    evenement_id BIGINT PRIMARY KEY,
    vaccination_id BIGINT NOT NULL,
    FOREIGN KEY (evenement_id) REFERENCES evenement_veterinaire(id) ON DELETE CASCADE,
    FOREIGN KEY (vaccination_id) REFERENCES vaccination(id),
    INDEX idx_rappel_en_attente_vaccination (vaccination_id)
);

CREATE TABLE IF NOT EXISTS traitement (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dossier_id BIGINT NOT NULL,
    FOREIGN KEY (dossier_id) REFERENCES dossier_medical(id),
    medicament TEXT NOT NULL,
    posologie TEXT NOT NULL,
    date_debut DATE NOT NULL,
    date_fin DATE,
    CHECK (date_fin >= date_debut),
    statut VARCHAR(255) NOT NULL CHECK (statut IN ('EN_COURS', 'TERMINE', 'SUSPENDU')),
    INDEX idx_traitement_dossier (dossier_id, date_debut DESC, id DESC)
);
