// Libellés et règles partagés par les pages MS1.
export const ESPECES = { CHIEN: 'Chien', CHAT: 'Chat', LAPIN: 'Lapin', OISEAU: 'Oiseau', AUTRE: 'Autre' }
export const SEXES = { MALE: 'Mâle', FEMELLE: 'Femelle' }
export const TAILLES = { PETIT: 'Petit', MOYEN: 'Moyen', GRAND: 'Grand' }
export const STATUTS = {
    DISPONIBLE: 'À adopter', RESERVE: 'Réservé', EN_ACCUEIL: "En famille d'accueil",
    EN_SOINS: 'En soins', ADOPTE: 'Adopté',
}

// Mêmes transitions que StatutAnimal.java (dossier technique, section 7.1).
// L'écran ne propose que celles-ci ; MS1 revérifie de toute façon (409 sinon).
export const TRANSITIONS = {
    DISPONIBLE: ['RESERVE', 'EN_ACCUEIL', 'EN_SOINS', 'ADOPTE'],
    RESERVE: ['DISPONIBLE', 'ADOPTE'],
    EN_ACCUEIL: ['DISPONIBLE', 'RESERVE', 'EN_SOINS', 'ADOPTE'],
    EN_SOINS: ['DISPONIBLE', 'EN_ACCUEIL'],
    ADOPTE: [],
}

export const MAX_PHOTOS = 5

export function dateFr(iso) {
    return iso ? new Date(iso).toLocaleDateString('fr-FR') : ''
}

export function dateHeureFr(iso) {
    return iso ? new Date(iso).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' }) : ''
}