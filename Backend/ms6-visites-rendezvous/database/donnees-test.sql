-- Donnees de test de MS6 (PostgreSQL, base visite_db).
-- A lancer apres le premier demarrage de MS6 (Hibernate cree les tables) :
--   docker exec -i postgres psql -U postgres -d visite_db < database/donnees-test.sql
-- Les dates sont relatives a aujourd'hui.

INSERT INTO creneau (date, heure_debut, heure_fin, capacite, places_restantes, version) VALUES
  (CURRENT_DATE + 3, '09:00', '09:30', 2, 2, 0),
  (CURRENT_DATE + 3, '09:30', '10:00', 2, 2, 0),
  (CURRENT_DATE + 3, '10:00', '10:30', 1, 1, 0),
  (CURRENT_DATE + 4, '14:00', '14:30', 3, 3, 0);

INSERT INTO evenement (titre, type, description, date, lieu, capacite, places_restantes, statut, version) VALUES
  ('Journee adoption', 'JOURNEE_ADOPTION', 'Portes ouvertes du refuge', CURRENT_TIMESTAMP + INTERVAL '10 days', 'Refuge', 30, 30, 'PLANIFIE', 0),
  ('Atelier soins du chat', 'ATELIER', 'Les gestes de base', CURRENT_TIMESTAMP + INTERVAL '20 days', 'Salle d''accueil', 12, 12, 'PLANIFIE', 0);
