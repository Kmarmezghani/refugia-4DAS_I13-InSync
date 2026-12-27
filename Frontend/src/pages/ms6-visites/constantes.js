// Libellés et petites fonctions partagés par les pages MS6.
export const STATUTS_VISITE = { CONFIRMEE: 'Confirmée', ANNULEE: 'Annulée', EFFECTUEE: 'Effectuée' }
export const TYPES_EVENEMENT = { JOURNEE_ADOPTION: "Journée d'adoption", ATELIER: 'Atelier' }

// "2026-12-30" -> "mercredi 30 décembre". On ajoute l'heure pour éviter un décalage de fuseau.
export function jourFr(date) {
    return date
        ? new Date(`${date}T00:00:00`).toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' })
        : ''
}

// Pour les tuiles de jour : { semaine: 'lun.', numero: 28, mois: 'déc.' }
export function jourCourt(date) {
    const d = new Date(`${date}T00:00:00`)
    return {
        semaine: d.toLocaleDateString('fr-FR', { weekday: 'short' }),
        numero: d.getDate(),
        mois: d.toLocaleDateString('fr-FR', { month: 'short' }),
    }
}

// "14:30:00" -> "14:30"
export function heureFr(heure) {
    return heure ? heure.slice(0, 5) : ''
}

// Début d'un créneau sous forme de Date (pour la règle des 24 h).
export function debutCreneau(creneau) {
    return new Date(`${creneau.date}T${creneau.heureDebut}`)
}

// "Aujourd'hui", "Demain", "Dans 3 jours"... pour une date "YYYY-MM-DD".
export function dansCombienDeJours(date) {
    const aujourdhui = new Date()
    aujourdhui.setHours(0, 0, 0, 0)
    const jours = Math.round((new Date(`${date}T00:00:00`) - aujourdhui) / 86400000)
    if (jours < 0) return ''
    if (jours === 0) return "Aujourd'hui"
    if (jours === 1) return 'Demain'
    return `Dans ${jours} jours`
}
