// Page « Créer un compte » (MS8). MS8 crée le compte dans Keycloak et le profil dans sa base.
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Message from '../../components/Message.jsx'

// Tout nouveau compte est un client (type ADOPTANT, rôle Keycloak CLIENT).
// PERSONNEL et ADMIN ne sont jamais proposés ici : un administrateur les attribue dans « Utilisateurs ».
const TYPE_INSCRIPTION = 'ADOPTANT'

const VIDE = {
    prenom: '', nom: '', email: '', motDePasse: '', telephone: '',
    rue: '', codePostal: '', ville: '', pays: '',
}

export default function Inscription() {
    const { etat, connecte, seConnecter } = useAuth()
    const [champs, setChamps] = useState(VIDE)
    const [motDePasseVisible, setMotDePasseVisible] = useState(false)
    const [envoi, setEnvoi] = useState(false)
    const [erreur, setErreur] = useState('')
    const [emailCree, setEmailCree] = useState('')   // rempli quand le compte est créé

    function modifier(evenement) {
        setChamps({ ...champs, [evenement.target.name]: evenement.target.value })
    }

    async function creer(evenement) {
        evenement.preventDefault()
        setEnvoi(true)
        setErreur('')

        // Un champ facultatif laissé vide devient null.
        const texte = (valeur) => valeur.trim() || null
        const adresse = {
            rue: texte(champs.rue), codePostal: texte(champs.codePostal),
            ville: texte(champs.ville), pays: texte(champs.pays),
        }

        try {
            // Les mêmes champs que CreationCompteRequest dans MS8.
            await api('/api/utilisateurs/inscription', {
                methode: 'POST',
                corps: {
                    nom: champs.nom.trim(),
                    prenom: champs.prenom.trim(),
                    email: champs.email.trim(),
                    motDePasse: champs.motDePasse,
                    telephone: texte(champs.telephone),
                    adresse: Object.values(adresse).some(Boolean) ? adresse : null,
                    type: TYPE_INSCRIPTION,
                },
            })
            setEmailCree(champs.email.trim())
            setChamps(VIDE)   // efface aussi le mot de passe de la mémoire de la page
            window.scrollTo(0, 0)
        } catch (e) {
            setErreur(e.status === 401 ? "L'inscription est refusée par la Gateway. Prévenez le refuge." : e.message)
        } finally {
            setEnvoi(false)
        }
    }

    if (emailCree) {
        return (
            <section className="page">
                <h1>Votre compte est créé</h1>
                <p>Connectez-vous avec {emailCree} et le mot de passe que vous venez de choisir.</p>
                <button className="bouton" disabled={etat !== 'pret'} onClick={() => seConnecter({ vers: '/', email: emailCree })}>Se connecter</button>
            </section>
        )
    }

    if (connecte) {
        return (
            <section className="page">
                <h1>Vous avez déjà un compte</h1>
                <p>Vous êtes connecté. Pour créer un autre compte, déconnectez-vous d'abord.</p>
                <Link className="bouton" to="/">Revenir à l'accueil</Link>
            </section>
        )
    }

    return (
        <section className="page">
            <h1>Créer un compte</h1>
            <p>Avec un compte, vous pouvez adopter, faire un don ou vous inscrire à un événement.</p>

            <form className="formulaire" onSubmit={creer}>
                <fieldset>
                    <legend>Vous</legend>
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
                    <label className="champ">
                        Téléphone (facultatif)
                        <input name="telephone" type="tel" autoComplete="tel" maxLength="20" pattern="[+0-9 ]*"
                               title="Chiffres, espaces et + uniquement" value={champs.telephone} onChange={modifier} />
                    </label>
                </fieldset>

                <fieldset>
                    <legend>Votre connexion</legend>
                    <label className="champ">
                        Adresse e-mail
                        <input name="email" type="email" autoComplete="email" maxLength="120" required value={champs.email} onChange={modifier} />
                    </label>
                    <div className="champ">
                        <label htmlFor="motDePasse">Mot de passe</label>
                        <div className="mot-de-passe">
                            <input id="motDePasse" name="motDePasse" type={motDePasseVisible ? 'text' : 'password'}
                                   autoComplete="new-password" minLength="8" maxLength="100" required
                                   aria-describedby="aideMotDePasse" value={champs.motDePasse} onChange={modifier} />
                            <button type="button" className="bouton discret" aria-pressed={motDePasseVisible}
                                    onClick={() => setMotDePasseVisible(!motDePasseVisible)}>
                                {motDePasseVisible ? 'Masquer' : 'Afficher'}
                            </button>
                        </div>
                        <small id="aideMotDePasse">8 caractères au minimum</small>
                    </div>
                </fieldset>

                <fieldset>
                    <legend>Votre adresse (facultatif)</legend>
                    <label className="champ">
                        Rue
                        <input name="rue" autoComplete="street-address" maxLength="120" value={champs.rue} onChange={modifier} />
                    </label>
                    <div className="deux-colonnes">
                        <label className="champ">
                            Code postal
                            <input name="codePostal" autoComplete="postal-code" maxLength="10" value={champs.codePostal} onChange={modifier} />
                        </label>
                        <label className="champ">
                            Ville
                            <input name="ville" autoComplete="address-level2" maxLength="60" value={champs.ville} onChange={modifier} />
                        </label>
                    </div>
                    <label className="champ">
                        Pays
                        <input name="pays" autoComplete="country-name" maxLength="60" value={champs.pays} onChange={modifier} />
                    </label>
                </fieldset>

                {erreur && <Message type="erreur">{erreur}</Message>}

                <button className="bouton" type="submit" disabled={envoi}>{envoi ? 'Création…' : 'Créer mon compte'}</button>
                <p>Vous avez déjà un compte ? <button type="button" className="lien" disabled={etat !== 'pret'} onClick={() => seConnecter({ vers: '/' })}>Se connecter</button></p>
            </form>
        </section>
    )
}