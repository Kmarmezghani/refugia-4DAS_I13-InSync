// Page « Mon compte » : voir et modifier ses informations et ses préférences (MS8).
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Message from '../../components/Message.jsx'

const TYPES = {
    ADOPTANT: 'Adoptant', FAMILLE_ACCUEIL: "Famille d'accueil", DONATEUR: 'Donateur',
    BENEVOLE: 'Bénévole', PERSONNEL: 'Personnel du refuge', ADMIN: 'Administrateur',
}

export default function MonCompte() {
    const { utilisateur } = useAuth()
    const [compte, setCompte] = useState(null)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)

    useEffect(() => {
        let actif = true
        setErreur('')
        // Le jeton contient l'identifiant Keycloak : MS8 retrouve le profil qui lui est relié.
        api(`/api/utilisateurs/keycloak/${utilisateur.id}`)
            .then((c) => actif && setCompte(c))
            .catch((e) => actif && setErreur(e.status === 404
                ? "Votre compte n'est pas encore relié à un profil. Contactez le refuge."
                : e.message))
        return () => { actif = false }
    }, [utilisateur.id, essai])

    if (erreur) {
        return (
            <section className="page">
                <h1>Mon compte</h1>
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>{erreur}</Message>
            </section>
        )
    }

    if (!compte) return <p className="page chargement" role="status">Chargement de votre compte…</p>

    const inscription = new Date(compte.dateInscription).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' })
    const desactive = compte.statut === 'DESACTIVE'

    return (
        <div className="page">
            <h1>Mon compte</h1>
            <p className="note">{TYPES[compte.type] ?? compte.type}, inscrit le {inscription}</p>

            {compte.statut === 'SUSPENDU' && <div className="bloc"><Message type="erreur">Votre compte est suspendu. Contactez le refuge pour en savoir plus.</Message></div>}
            {desactive && <div className="bloc"><Message type="erreur">Votre compte est désactivé : il ne peut plus être modifié.</Message></div>}

            <section className="bloc"><Informations compte={compte} bloque={desactive} /></section>
            <section className="bloc"><Preferences compte={compte} bloque={desactive} /></section>
        </div>
    )
}

// Premier formulaire : PUT /api/utilisateurs/{id}
function Informations({ compte, bloque }) {
    // nouveau : MS8 met aussi Keycloak à jour ; on renouvelle le jeton pour afficher le nouveau nom en haut
    const { rafraichirProfil } = useAuth()
    const [champs, setChamps] = useState({
        prenom: compte.prenom,
        nom: compte.nom,
        telephone: compte.telephone ?? '',
        rue: compte.adresse?.rue ?? '',
        codePostal: compte.adresse?.codePostal ?? '',
        ville: compte.adresse?.ville ?? '',
        pays: compte.adresse?.pays ?? '',
    })
    const { envoi, retour, setRetour, enregistrer } = useEnregistrement()

    function modifier(evenement) {
        setChamps({ ...champs, [evenement.target.name]: evenement.target.value })
        setRetour(null)
    }

    function envoyer(evenement) {
        evenement.preventDefault()
        const texte = (valeur) => valeur.trim() || null
        const adresse = {
            rue: texte(champs.rue), codePostal: texte(champs.codePostal),
            ville: texte(champs.ville), pays: texte(champs.pays),
        }
        enregistrer(`/api/utilisateurs/${compte.id}`, {
            nom: champs.nom.trim(),
            prenom: champs.prenom.trim(),
            email: compte.email,   // obligatoire dans ProfilRequest, mais jamais modifié ici
            telephone: texte(champs.telephone),
            adresse: Object.values(adresse).some(Boolean) ? adresse : null,
        }, 'Informations enregistrées.', rafraichirProfil)   // nouveau : rafraîchit le nom affiché après le succès
    }

    return (
        <form className="formulaire" onSubmit={envoyer}>
            <fieldset disabled={bloque}>
                <legend>Mes informations</legend>
                <div className="deux-colonnes">
                    <label className="champ">
                        Prénom
                        <input name="prenom" autoComplete="given-name" maxLength="60" required value={champs.prenom} onChange={modifier} />
                    </label>
                    <label className="champ">
                        Nom
                        <input name="nom" autoComplete="family-name" maxLength="60" required value={champs.nom} onChange={modifier} />
                    </label>
                </div>
                <div>
                    <strong>Adresse e-mail</strong>
                    <p>{compte.email}</p>
                    <p className="note">Elle sert aussi à vous connecter. Pour la changer, contactez le refuge.</p>
                </div>
                <label className="champ">
                    Téléphone (facultatif)
                    <input name="telephone" type="tel" autoComplete="tel" maxLength="20" pattern="[+0-9 ]*"
                           title="Chiffres, espaces et + uniquement" value={champs.telephone} onChange={modifier} />
                </label>
                <label className="champ">
                    Rue (facultatif)
                    <input name="rue" autoComplete="street-address" maxLength="120" value={champs.rue} onChange={modifier} />
                </label>
                <div className="deux-colonnes">
                    <label className="champ">
                        Code postal (facultatif)
                        <input name="codePostal" autoComplete="postal-code" maxLength="10" value={champs.codePostal} onChange={modifier} />
                    </label>
                    <label className="champ">
                        Ville (facultatif)
                        <input name="ville" autoComplete="address-level2" maxLength="60" value={champs.ville} onChange={modifier} />
                    </label>
                </div>
                <label className="champ">
                    Pays (facultatif)
                    <input name="pays" autoComplete="country-name" maxLength="60" value={champs.pays} onChange={modifier} />
                </label>
            </fieldset>

            {retour && <Message type={retour.type}>{retour.texte}</Message>}
            <button className="bouton" type="submit" disabled={envoi || bloque}>{envoi ? 'Enregistrement…' : 'Enregistrer mes informations'}</button>
        </form>
    )
}

// Second formulaire : PUT /api/utilisateurs/{id}/preferences
function Preferences({ compte, bloque }) {
    const [champs, setChamps] = useState({
        notificationsEmail: compte.preferences?.notificationsEmail ?? true,
        notificationsSms: compte.preferences?.notificationsSms ?? false,
        newsletter: compte.preferences?.newsletter ?? false,
        langue: compte.preferences?.langue ?? 'fr',
    })
    const { envoi, retour, setRetour, enregistrer } = useEnregistrement()

    function modifier({ target }) {
        setChamps({ ...champs, [target.name]: target.type === 'checkbox' ? target.checked : target.value })
        setRetour(null)
    }

    function envoyer(evenement) {
        evenement.preventDefault()
        enregistrer(`/api/utilisateurs/${compte.id}/preferences`, champs, 'Préférences enregistrées.')
    }

    return (
        <form className="formulaire" onSubmit={envoyer}>
            <fieldset disabled={bloque}>
                <legend>Mes préférences</legend>
                <label className="case">
                    <input type="checkbox" name="notificationsEmail" checked={champs.notificationsEmail} onChange={modifier} />
                    Me prévenir par e-mail
                </label>
                <label className="case">
                    <input type="checkbox" name="notificationsSms" checked={champs.notificationsSms} onChange={modifier} />
                    Me prévenir par SMS
                </label>
                <label className="case">
                    <input type="checkbox" name="newsletter" checked={champs.newsletter} onChange={modifier} />
                    Recevoir les nouvelles du refuge
                </label>
                <label className="champ">
                    Langue des messages
                    <select name="langue" value={champs.langue} onChange={modifier}>
                        <option value="fr">Français</option>
                        <option value="en">Anglais</option>
                        <option value="ar">Arabe</option>
                    </select>
                </label>
            </fieldset>

            {retour && <Message type={retour.type}>{retour.texte}</Message>}
            <button className="bouton" type="submit" disabled={envoi || bloque}>{envoi ? 'Enregistrement…' : 'Enregistrer mes préférences'}</button>
        </form>
    )
}

// Partagé par les deux formulaires : envoyer avec PUT, puis afficher le succès ou l'erreur.
// nouveau : "apres" (facultatif) est appelé seulement si l'enregistrement a réussi.
function useEnregistrement() {
    const [envoi, setEnvoi] = useState(false)
    const [retour, setRetour] = useState(null)   // { type: 'succes' ou 'erreur', texte }

    async function enregistrer(chemin, corps, texteSucces, apres) {
        setEnvoi(true)
        setRetour(null)
        try {
            await api(chemin, { methode: 'PUT', corps })
            setRetour({ type: 'succes', texte: texteSucces })
            if (apres) await apres()
        } catch (e) {
            setRetour({ type: 'erreur', texte: e.message })
        } finally {
            setEnvoi(false)
        }
    }

    return { envoi, retour, setRetour, enregistrer }
}