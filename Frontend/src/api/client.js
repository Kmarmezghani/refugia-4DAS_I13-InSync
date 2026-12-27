// Toutes les pages passent par cette fonction pour appeler la Gateway.
//   await api('/api/animaux')
//   await api('/api/demandes', { methode: 'POST', corps: { animalId: 1 } })
//   await api('/api/animaux/1/photos/fichier', { methode: 'POST', corps: formData })  // envoi de fichier
import keycloak from '../auth/keycloak.js'

export class ErreurApi extends Error {
    constructor(status, message) {
        super(message)
        this.status = status
    }
}

const MESSAGES = {
    401: 'Votre session a expiré. Reconnectez-vous.',
    403: "Votre compte n'a pas le droit de faire cette action.",
    404: "Cet élément n'existe pas ou plus.",
    413: 'Le fichier est trop volumineux.',
    503: 'Ce service est arrêté pour le moment. Réessayez dans une minute.',
}

export async function api(chemin, { methode = 'GET', corps } = {}) {
    const entetes = {}
    // Un FormData (envoi de fichier) part tel quel : le navigateur choisit lui-même le Content-Type.
    const estFormulaire = corps instanceof FormData
    if (corps !== undefined && !estFormulaire) entetes['Content-Type'] = 'application/json'

    if (keycloak.authenticated) {
        // Le jeton dure 5 minutes : on le renouvelle s'il expire dans moins de 30 secondes.
        try {
            await keycloak.updateToken(30)
        } catch {
            throw new ErreurApi(401, MESSAGES[401])
        }
        entetes.Authorization = `Bearer ${keycloak.token}`
    }

    let reponse
    try {
        reponse = await fetch(chemin, {
            method: methode,
            headers: entetes,
            body: corps === undefined ? undefined : estFormulaire ? corps : JSON.stringify(corps),
        })
    } catch {
        throw new ErreurApi(0, 'Connexion impossible. Vérifiez que l’application est lancée.')
    }

    const texte = await reponse.text()
    let donnees = null
    try {
        donnees = texte ? JSON.parse(texte) : null
    } catch {
        // La réponse n'est pas du JSON (page d'erreur, par exemple).
    }

    if (!reponse.ok) {
        throw new ErreurApi(
            reponse.status,
            donnees?.message || MESSAGES[reponse.status] || `La demande a échoué (code ${reponse.status}).`,
        )
    }
    return donnees
}