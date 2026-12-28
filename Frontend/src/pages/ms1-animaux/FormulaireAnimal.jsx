// Créer (/gestion/animaux/nouveau) ou modifier (/gestion/animaux/:id/modifier) un animal.
// Contrôle de saisie dans l'application (mêmes règles que AnimalRequest de MS1), sans les messages du navigateur.
import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { ESPECES, SEXES, TAILLES } from './constantes.js'
import './animaux.css'

/** Date du jour au format AAAA-MM-JJ, selon l'heure locale (et non UTC). */
const aujourdhui = () => {
    const d = new Date()
    const deux = (n) => String(n).padStart(2, '0')
    return `${d.getFullYear()}-${deux(d.getMonth() + 1)}-${deux(d.getDate())}`
}

const VIDE = {
    nom: '', espece: 'CHIEN', race: '', sexe: 'MALE', dateNaissance: '', taille: 'MOYEN',
    description: '', niveauEnergie: 3, ententeEnfants: false, ententeAutresAnimaux: false, dateArrivee: aujourdhui(),
}

/** Retourne { champ: message } pour chaque champ invalide (objet vide si tout est correct). */
function valider(f) {
    const erreurs = {}
    const jour = aujourdhui()

    const nom = f.nom.trim()
    if (!nom) erreurs.nom = 'Le nom est obligatoire.'
    else if (nom.length < 2) erreurs.nom = 'Le nom doit contenir au moins 2 caractères.'
    else if (nom.length > 60) erreurs.nom = 'Le nom ne doit pas dépasser 60 caractères.'

    if (!ESPECES[f.espece]) erreurs.espece = "Choisissez l'espèce."
    if (!SEXES[f.sexe]) erreurs.sexe = 'Choisissez le sexe.'
    if (!TAILLES[f.taille]) erreurs.taille = 'Choisissez la taille.'

    if (f.race.trim().length > 60) erreurs.race = 'La race ne doit pas dépasser 60 caractères.'

    if (f.dateNaissance && f.dateNaissance > jour) {
        erreurs.dateNaissance = 'La date de naissance ne peut pas être dans le futur.'
    }

    if (!f.dateArrivee) erreurs.dateArrivee = "La date d'arrivée est obligatoire."
    else if (f.dateArrivee > jour) erreurs.dateArrivee = "La date d'arrivée ne peut pas être dans le futur."
    else if (f.dateNaissance && f.dateArrivee < f.dateNaissance) {
        erreurs.dateArrivee = "La date d'arrivée au refuge ne peut pas être avant la date de naissance."
    }

    if (f.description.trim().length > 1000) {
        erreurs.description = 'La description ne doit pas dépasser 1000 caractères.'
    }

    const energie = String(f.niveauEnergie).trim()
    if (energie === '') erreurs.niveauEnergie = "Le niveau d'énergie est obligatoire."
    else if (!/^\d+$/.test(energie) || Number(energie) < 1 || Number(energie) > 5) {
        erreurs.niveauEnergie = "Le niveau d'énergie doit être un nombre entier de 1 à 5."
    }

    return erreurs
}

/** Petit message rouge sous un champ. */
function ErreurChamp({ id, texte }) {
    if (!texte) return null
    return <span id={id} className="erreur-champ" role="alert">{texte}</span>
}

export default function FormulaireAnimal() {
    const { id } = useParams()
    const modification = Boolean(id)
    const navigate = useNavigate()

    const [form, setForm] = useState(modification ? null : VIDE)
    const [envoi, setEnvoi] = useState(false)
    const [erreur, setErreur] = useState('')          // erreur renvoyée par MS1
    const [erreurs, setErreurs] = useState({})        // erreurs de saisie, par champ

    useEffect(() => {
        if (!modification) return
        api(`/api/animaux/${id}`)
            .then((a) => setForm({
                nom: a.nom, espece: a.espece, race: a.race ?? '', sexe: a.sexe,
                dateNaissance: a.dateNaissance ?? '', taille: a.taille, description: a.description ?? '',
                niveauEnergie: a.niveauEnergie, ententeEnfants: a.ententeEnfants,
                ententeAutresAnimaux: a.ententeAutresAnimaux, dateArrivee: a.dateArrivee ?? '',
            }))
            .catch((e) => setErreur(e.message))
    }, [id, modification])

    /** Met à jour un champ et efface son message d'erreur dès que l'utilisateur le corrige. */
    const champ = (nom) => (e) => {
        const valeur = e.target.type === 'checkbox' ? e.target.checked : e.target.value
        setForm({ ...form, [nom]: valeur })
        if (erreurs[nom]) {
            const reste = { ...erreurs }
            delete reste[nom]
            setErreurs(reste)
        }
    }

    /** Attributs communs : bordure rouge et lien vers le message pour les lecteurs d'écran. */
    const aide = (nom) => ({
        'aria-invalid': Boolean(erreurs[nom]),
        'aria-describedby': erreurs[nom] ? `erreur-${nom}` : undefined,
        className: erreurs[nom] ? 'champ-invalide' : undefined,
    })

    async function envoyer(e) {
        e.preventDefault()
        setErreur('')
        const trouvees = valider(form)
        setErreurs(trouvees)
        if (Object.keys(trouvees).length > 0) {
            const premier = document.querySelector('[aria-invalid="true"]')
            if (premier) premier.focus()
            return
        }

        setEnvoi(true)
        const corps = {
            ...form,
            nom: form.nom.trim(),
            race: form.race.trim() || null,
            description: form.description.trim() || null,
            dateNaissance: form.dateNaissance || null,
            dateArrivee: form.dateArrivee || null,
            niveauEnergie: Number(form.niveauEnergie),
        }
        try {
            const animal = modification
                ? await api(`/api/animaux/${id}`, { methode: 'PUT', corps })
                : await api('/api/animaux', { methode: 'POST', corps })
            navigate(`/animaux/${animal.id}`)
        } catch (err) {
            setErreur(err.message)   // 400 : liste des champs refusés par MS1
            setEnvoi(false)
        }
    }

    if (!form) {
        return (
            <section className="page">
                {erreur ? <Message type="erreur">{erreur}</Message> : <p className="chargement" role="status">Chargement…</p>}
            </section>
        )
    }

    const nbErreurs = Object.keys(erreurs).length

    return (
        <section className="page">
            <p><Link to={modification ? `/animaux/${id}` : '/animaux'}>← Retour</Link></p>
            <h1>{modification ? `Modifier ${form.nom}` : 'Nouvel animal'}</h1>

            {/* noValidate : le navigateur n'affiche plus ses propres messages, c'est l'application qui contrôle */}
            <form className="formulaire" onSubmit={envoyer} noValidate>
                <label>
                    Nom *
                    <input value={form.nom} onChange={champ('nom')} {...aide('nom')} />
                    <ErreurChamp id="erreur-nom" texte={erreurs.nom} />
                </label>
                <div className="colonnes">
                    <label>
                        Espèce *
                        <select value={form.espece} onChange={champ('espece')} {...aide('espece')}>
                            {Object.entries(ESPECES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
                        </select>
                        <ErreurChamp id="erreur-espece" texte={erreurs.espece} />
                    </label>
                    <label>
                        Race
                        <input value={form.race} onChange={champ('race')} {...aide('race')} />
                        <ErreurChamp id="erreur-race" texte={erreurs.race} />
                    </label>
                </div>
                <div className="colonnes">
                    <label>
                        Sexe *
                        <select value={form.sexe} onChange={champ('sexe')} {...aide('sexe')}>
                            {Object.entries(SEXES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
                        </select>
                        <ErreurChamp id="erreur-sexe" texte={erreurs.sexe} />
                    </label>
                    <label>
                        Taille *
                        <select value={form.taille} onChange={champ('taille')} {...aide('taille')}>
                            {Object.entries(TAILLES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
                        </select>
                        <ErreurChamp id="erreur-taille" texte={erreurs.taille} />
                    </label>
                </div>
                <div className="colonnes">
                    <label>
                        Date de naissance (facultative si inconnue)
                        <input type="date" value={form.dateNaissance} onChange={champ('dateNaissance')} {...aide('dateNaissance')} />
                        <ErreurChamp id="erreur-dateNaissance" texte={erreurs.dateNaissance} />
                    </label>
                    <label>
                        Date d'arrivée *
                        <input type="date" value={form.dateArrivee} onChange={champ('dateArrivee')} {...aide('dateArrivee')} />
                        <ErreurChamp id="erreur-dateArrivee" texte={erreurs.dateArrivee} />
                    </label>
                </div>
                <label>
                    Description ({form.description.length}/1000)
                    <textarea rows={4} value={form.description} onChange={champ('description')} {...aide('description')} />
                    <ErreurChamp id="erreur-description" texte={erreurs.description} />
                </label>
                <label>
                    Niveau d'énergie (1 à 5) *
                    <input type="number" value={form.niveauEnergie} onChange={champ('niveauEnergie')} {...aide('niveauEnergie')} />
                    <ErreurChamp id="erreur-niveauEnergie" texte={erreurs.niveauEnergie} />
                </label>
                <label className="case">
                    <input type="checkbox" checked={form.ententeEnfants} onChange={champ('ententeEnfants')} />
                    S'entend avec les enfants
                </label>
                <label className="case">
                    <input type="checkbox" checked={form.ententeAutresAnimaux} onChange={champ('ententeAutresAnimaux')} />
                    S'entend avec les autres animaux
                </label>

                <p className="mention">* champ obligatoire</p>

                {nbErreurs > 0 && (
                    <Message type="erreur">
                        {nbErreurs === 1 ? '1 champ est à corriger.' : `${nbErreurs} champs sont à corriger.`}
                    </Message>
                )}
                {erreur && <Message type="erreur">{erreur}</Message>}
                <button className="bouton" disabled={envoi}>
                    {envoi ? 'Enregistrement…' : modification ? 'Enregistrer' : "Créer l'animal"}
                </button>
            </form>
        </section>
    )
}