-- Migration : passage des champs descriptifs de animal vers fiche (relation 1-1)

INSERT INTO fiche (animal_id, description, niveau_energie, entente_enfants,
                   entente_autres_animaux, besoins_particuliers, publiee, date_mise_a_jour)
SELECT a.id, a.description, a.niveau_energie, a.entente_enfants,
       a.entente_autres_animaux, NULL, false, now()
FROM animal a
WHERE NOT EXISTS (SELECT 1 FROM fiche f WHERE f.animal_id = a.id);

ALTER TABLE animal
DROP COLUMN description,
    DROP COLUMN niveau_energie,
    DROP COLUMN entente_enfants,
    DROP COLUMN entente_autres_animaux;