// Rend les informations de connexion disponibles dans toutes les pages.
// Dans une page : const { connecte, utilisateur, aLeRole, seConnecter } = useAuth()
import { createContext, useContext, useEffect, useState } from 'react'
import keycloak, { demarrage } from './keycloak.js'

const AuthContext = createContext(null)

export function useAuth() {
    return useContext(AuthContext)
}

export function AuthProvider({ children }) {
    // etat : "chargement", puis "pret", ou "erreur" si Keycloak ne répond pas
    const [etat, setEtat] = useState('chargement')
    // Change après un renouvellement forcé du jeton : redessine l'en-tête avec le nouveau nom
    const [, setVersion] = useState(0)

    useEffect(() => {
        demarrage.then(() => setEtat('pret')).catch(() => setEtat('erreur'))
    }, [])

    const connecte = etat === 'pret' && Boolean(keycloak.authenticated)
    const jeton = connecte ? keycloak.tokenParsed : null
    const roles = jeton?.realm_access?.roles ?? []

    const valeur = {
        etat,
        connecte,
        // id = "sub" du jeton : c'est le clientId utilisé par MS2
        utilisateur: jeton && {
            id: jeton.sub,
            nom: jeton.given_name || jeton.name || jeton.preferred_username,
            email: jeton.email,
        },
        aLeRole: (role) => roles.includes(role),
        // Facultatif : seConnecter({ vers: '/animaux', email: 'a@b.com' }) choisit la page de retour et pré-remplit l'e-mail.
        seConnecter: ({ vers, email } = {}) => keycloak.login({
            redirectUri: vers ? window.location.origin + vers : window.location.href,
            loginHint: email,
        }),
        seDeconnecter: () => keycloak.logout({ redirectUri: window.location.origin }),
        // Après une modification du profil (MS8 met Keycloak à jour) : demande un nouveau jeton
        // tout de suite, pour afficher le nouveau nom sans recharger la page.
        rafraichirProfil: async () => {
            if (!keycloak.authenticated) return
            try {
                await keycloak.updateToken(-1)   // -1 : renouvelle même si le jeton est encore valide
            } catch {
                // Session expirée : le nom se mettra à jour à la prochaine connexion.
            }
            setVersion((v) => v + 1)
        },
    }

    return <AuthContext.Provider value={valeur}>{children}</AuthContext.Provider>
}