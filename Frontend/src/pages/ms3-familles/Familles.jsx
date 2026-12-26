// Page « Familles d'accueil » (MS3), réservée au PERSONNEL et à l'ADMIN.
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { ESPECES } from '../ms1-animaux/constantes.js'
import Statistiques from './Statistiques.jsx'
import Placements from './Placements.jsx'
import Assistant from './Assistant.jsx'
import Alertes from './Alertes.jsx'
import { Tiroir, especeTexte } from './commun.jsx'
import './familles.css'

export default function Familles() {
    const [familles, setFamilles] = useState(null)
    const [recherche, setRecherche] = useState('')
    const [statut, setStatut] = useState('')
    const [espece, setEspece] = useState('')
    const [disponibles, setDisponibles] = useState(false)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)
    const [panneau, setPanneau] = useState(null) // { type: 'form' | 'placements' | 'assistant', id }

    useEffect(() => {
        api('/api/familles?size=100')
            .then((r) => { setFamilles(r?.content ?? []); setErreur('') })
            .catch((e) => setErreur(e.message))
    }, [essai])

    const recharger = () => setEssai((n) => n + 1)
    const fermer = () => setPanneau(null)
    const termine = () => { fermer(); recharger() }
    const choisie = familles?.find((f) => f.id === panneau?.id)
    const visibles = (familles ?? []).filter((f) =>
        `${f.nom} ${f.email} ${f.adresse}`.toLowerCase().includes(recherche.toLowerCase())
        && (!statut || f.statut === statut)
        && (!espece || f.especesAcceptees?.includes(espece))
        && (!disponibles || (f.statut === 'ACTIVE' && f.placesLibres > 0)))

    async function changerStatut(f) {
        try {
            await api(`/api/familles/${f.id}/statut?statut=${f.statut === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'}`, { methode: 'PATCH' })
            recharger()
        } catch (e) { setErreur(e.message) }
    }

    return (
        <section className="page">
            <div className="titre-rang">
                <h1>Familles d’accueil</h1>
                <div className="actions">
                    <button className="bouton" onClick={() => setPanneau({ type: 'assistant' })}>Placer un animal</button>
                    <button className="bouton discret" onClick={() => setPanneau({ type: 'form' })}>Ajouter une famille</button>
                </div>
            </div>
            <Statistiques key={`s${essai}`} />
            <Alertes key={`a${essai}`} ouvrir={(id) => setPanneau({ type: 'placements', id })} apresChangement={recharger} />

            <div className="ms3-filtres">
                <input type="search" aria-label="Rechercher" placeholder="Nom, e-mail ou adresse…" value={recherche} onChange={(e) => setRecherche(e.target.value)} />
                <select aria-label="Statut" value={statut} onChange={(e) => setStatut(e.target.value)}>
                    <option value="">Tous les statuts</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option>
                </select>
                <select aria-label="Espèce" value={espece} onChange={(e) => setEspece(e.target.value)}>
                    <option value="">Toutes les espèces</option>
                    {Object.entries(ESPECES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
                </select>
                <label><input type="checkbox" checked={disponibles} onChange={(e) => setDisponibles(e.target.checked)} /> Avec une place libre</label>
            </div>

            {erreur && <Message type="erreur" action={<button className="bouton discret" onClick={recharger}>Réessayer</button>}>{erreur}</Message>}
            {!familles && !erreur && <p className="chargement" role="status">Chargement…</p>}
            {familles && !visibles.length && <Message>Aucune famille ne correspond.</Message>}

            <ul className="ms3-grille">
                {visibles.map((f) => (
                    <li key={f.id} className="ms3-carte">
                        <div className="ms3-ligne ms3-tete">
                            <h2>{f.nom}</h2>
                            <span className="ms3-badge">{f.statut === 'ACTIVE' ? 'Active' : 'Inactive'}</span>
                        </div>
                        <p className="note">{[f.email, f.telephone, f.adresse].filter(Boolean).join(' · ')}</p>
                        <p>{f.especesAcceptees?.map((e) => <span key={e} className="ms3-puce">{especeTexte(e)}</span>)}</p>
                        <div className="ms3-places" aria-hidden="true">
                            {Array.from({ length: Math.min(f.capacite, 12) }, (_, i) => <i key={i} className={i < f.placesUtilisees ? 'pris' : ''} />)}
                        </div>
                        <p>{f.placesUtilisees} / {f.capacite} place(s) occupée(s)</p>
                        <div className="actions">
                            <button className="bouton" onClick={() => setPanneau({ type: 'placements', id: f.id })}>Placements</button>
                            <button className="bouton discret" onClick={() => setPanneau({ type: 'form', id: f.id })}>Modifier</button>
                            <button className="bouton discret" onClick={() => changerStatut(f)}>{f.statut === 'ACTIVE' ? 'Désactiver' : 'Activer'}</button>
                        </div>
                    </li>
                ))}
            </ul>

            {panneau?.type === 'assistant' && <Tiroir titre="Placer un animal" fermer={fermer}><Assistant enregistre={termine} /></Tiroir>}
            {panneau?.type === 'form' && (
                <Tiroir titre={choisie ? `Modifier ${choisie.nom}` : 'Nouvelle famille'} fermer={fermer}>
                    <FormulaireFamille famille={choisie ?? {}} fermer={fermer} enregistre={termine} />
                </Tiroir>
            )}
            {panneau?.type === 'placements' && choisie && (
                <Tiroir titre={choisie.nom} fermer={fermer}><Placements famille={choisie} apresChangement={recharger} /></Tiroir>
            )}
        </section>
    )
}

// Le même formulaire sert à créer et à modifier.
function FormulaireFamille({ famille, fermer, enregistre }) {
    const [utilisateurs, setUtilisateurs] = useState([])
    const [utilisateurId, setUtilisateurId] = useState(famille.utilisateurId ?? '')
    const [capacite, setCapacite] = useState(famille.capacite ?? 1)
    const [especes, setEspeces] = useState(famille.especesAcceptees ?? [])
    const [erreur, setErreur] = useState('')
    const [envoi, setEnvoi] = useState(false)

    // La liste des comptes actifs vient de MS8 (seulement si la famille n'a pas encore d'utilisateur).
    useEffect(() => {
        if (famille.utilisateurId) return
        api('/api/utilisateurs?statut=ACTIF&size=100')
            .then((r) => setUtilisateurs(r?.content ?? []))
            .catch((e) => setErreur(e.message))
    }, [famille.utilisateurId])

    const cocher = (e) =>
        setEspeces(especes.includes(e) ? especes.filter((x) => x !== e) : [...especes, e])

    async function envoyer(evenement) {
        evenement.preventDefault() // empêche le rechargement de la page
        // Nos propres messages, à la place des bulles du navigateur.
        if (!utilisateurId) return setErreur('Choisissez le compte de la famille.')
        if (!(Number(capacite) >= 1)) return setErreur('La capacité doit être au moins 1.')
        if (especes.length === 0) return setErreur('Cochez au moins une espèce.')
        setEnvoi(true)
        setErreur('')
        try {
            await api(famille.id ? `/api/familles/${famille.id}` : '/api/familles', {
                methode: famille.id ? 'PUT' : 'POST',
                corps: { utilisateurId: Number(utilisateurId), capacite: Number(capacite), especesAcceptees: especes },
            })
            enregistre()
        } catch (e) {
            setErreur(e.message)
            setEnvoi(false)
        }
    }

    return (
        <form className="formulaire" onSubmit={envoyer} noValidate>
            <fieldset>
                <legend>Informations</legend>

                {!famille.utilisateurId && (
                    <label className="champ">
                        Compte de la famille
                        <select required value={utilisateurId} onChange={(e) => setUtilisateurId(e.target.value)}>
                            <option value="">Choisir…</option>
                            {utilisateurs.map((u) => <option key={u.id} value={u.id}>{u.prenom} {u.nom} ({u.email})</option>)}
                        </select>
                    </label>
                )}

                <label className="champ court">
                    Capacité
                    <input type="number" min="1" required value={capacite} onChange={(e) => setCapacite(e.target.value)} />
                </label>

                <div className="choix">
                    {Object.entries(ESPECES).map(([v, t]) => (
                        <label key={v}>
                            <input type="checkbox" checked={especes.includes(v)} onChange={() => cocher(v)} />
                            {t}
                        </label>
                    ))}
                </div>
            </fieldset>

            {erreur && <Message type="erreur">{erreur}</Message>}

            <div className="actions">
                <button className="bouton" disabled={envoi}>{envoi ? 'Enregistrement…' : 'Enregistrer'}</button>
                <button type="button" className="bouton discret" onClick={fermer}>Annuler</button>
            </div>
        </form>
    )
}
