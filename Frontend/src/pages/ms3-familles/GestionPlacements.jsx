// Page « Gestion des placements » (MS3), réservée au PERSONNEL et à l'ADMIN.
import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import Assistant from './Assistant.jsx'
import { aujourdhui, especeTexte } from './commun.jsx'
import { telechargerConvention } from './conventionPdf.js'
import './familles.css'

const STATUTS = {
    EN_COURS: 'En cours',
    TERMINE: 'Terminé',
    ANNULE: 'Annulé',
}

const ISSUES = {
    ADOPTION: 'Adoption',
    RETOUR_AU_REFUGE: 'Retour au refuge',
    ANNULATION: 'Annulation',
}

const formatDate = (d) =>
    d ? new Date(d).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' }) : '—'

const jours = (a, b) => Math.max(0, Math.round((new Date(b) - new Date(a)) / 86400000))

export default function GestionPlacements() {
    const [placements, setPlacements] = useState([])
    const [animaux, setAnimaux] = useState({})
    const [onglet, setOnglet] = useState('TOUS') // TOUS | EN_COURS | RETARD | TERMINE | ANNULE
    const [recherche, setRecherche] = useState('')
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)
    const [assistantOuvert, setAssistantOuvert] = useState(false)
    const [confirmation, setConfirmation] = useState(null) // { id, action }
    const [pdfEnCours, setPdfEnCours] = useState(null)

    const today = aujourdhui()

    // Fermeture du tiroir avec Échap
    useEffect(() => {
        if (!assistantOuvert) return
        const surTouche = (e) => e.key === 'Escape' && setAssistantOuvert(false)
        window.addEventListener('keydown', surTouche)
        return () => window.removeEventListener('keydown', surTouche)
    }, [assistantOuvert])

    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')

        api('/api/placements?size=200')
            .then(async (res) => {
                const liste = Array.isArray(res) ? res : (res?.content ?? [])
                const idsUniques = [...new Set(liste.map((p) => p.animalId))]
                const paires = await Promise.all(
                    idsUniques.map((id) =>
                        api(`/api/animaux/${id}`)
                            .then((a) => [id, a])
                            .catch(() => [id, { id, nom: `Animal n°${id}` }])
                    )
                )
                if (!actif) return
                setAnimaux(Object.fromEntries(paires))
                setPlacements([...liste].sort((a, b) => b.id - a.id))
            })
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))

        return () => { actif = false }
    }, [essai])

    const estEnRetard = (p) => p.statut === 'EN_COURS' && p.dateFinPrevue && p.dateFinPrevue < today

    const compteurs = useMemo(() => ({
        tous: placements.length,
        enCours: placements.filter((p) => p.statut === 'EN_COURS').length,
        retard: placements.filter(estEnRetard).length,
        adoptions: placements.filter((p) => p.issue === 'ADOPTION').length,
        termines: placements.filter((p) => p.statut === 'TERMINE').length,
        annules: placements.filter((p) => p.statut === 'ANNULE').length,
    }), [placements, today])

    const filtres = useMemo(() => {
        const q = recherche.trim().toLowerCase()
        return placements.filter((p) => {
            if (onglet === 'EN_COURS' && p.statut !== 'EN_COURS') return false
            if (onglet === 'RETARD' && !estEnRetard(p)) return false
            if (onglet === 'TERMINE' && p.statut !== 'TERMINE') return false
            if (onglet === 'ANNULE' && p.statut !== 'ANNULE') return false

            if (!q) return true
            const animal = animaux[p.animalId]
            const texte = [
                animal?.nom,
                animal?.espece,
                animal?.race,
                p.famille?.nom,
                p.famille?.email,
                p.notes,
                `#${p.id}`,
            ].filter(Boolean).join(' ').toLowerCase()
            return texte.includes(q)
        })
    }, [placements, animaux, onglet, recherche, today])

    async function executerAction() {
        const { id, action } = confirmation
        const url = action === 'terminer'
            ? `/api/placements/${id}/terminer?issue=RETOUR_AU_REFUGE`
            : `/api/placements/${id}/annuler`
        setErreur('')
        try {
            await api(url, { methode: 'PATCH' })
            setConfirmation(null)
            setEssai((n) => n + 1)
        } catch (e) {
            setErreur(e.message)
            setConfirmation(null)
        }
    }

    async function ouvrirConvention(id) {
        setErreur('')
        setPdfEnCours(id)
        try {
            await telechargerConvention(id)
        } catch (e) {
            setErreur(e.message)
        } finally {
            setPdfEnCours(null)
        }
    }

    return (
        <section className="page">
            <div className="titre-rang">
                <div>
                    <h1>Placements</h1>
                    <p className="note">Vue globale des accueils en cours, retards et conventions PDF.</p>
                </div>
                <div className="actions">
                    <Link to="/gestion/familles" className="bouton discret">Voir les familles</Link>
                    <button className="bouton" onClick={() => setAssistantOuvert(true)}>Placer un animal</button>
                </div>
            </div>

            <div className="ms3-kpi-barre">
                <div className="ms3-kpi">
                    <strong>{compteurs.enCours}</strong>
                    <span>En cours</span>
                </div>
                <div className={`ms3-kpi ${compteurs.retard > 0 ? 'alerte' : ''}`}>
                    <strong>{compteurs.retard}</strong>
                    <span>En retard</span>
                </div>
                <div className="ms3-kpi">
                    <strong>{compteurs.adoptions}</strong>
                    <span>Aboutis en adoption</span>
                </div>
                <div className="ms3-kpi">
                    <strong>{compteurs.tous}</strong>
                    <span>Placements au total</span>
                </div>
            </div>

            <div className="ms3-barre-outils">
                <div className="ms3-onglets" role="tablist" aria-label="Filtrer par statut">
                    {[
                        ['TOUS', `Tous (${compteurs.tous})`],
                        ['EN_COURS', `En cours (${compteurs.enCours})`],
                        ['RETARD', `En retard (${compteurs.retard})`],
                        ['TERMINE', `Terminés (${compteurs.termines})`],
                        ['ANNULE', `Annulés (${compteurs.annules})`],
                    ].map(([cle, libelle]) => (
                        <button
                            key={cle}
                            type="button"
                            role="tab"
                            aria-selected={onglet === cle}
                            className={`ms3-onglet ${onglet === cle ? 'actif' : ''}`}
                            onClick={() => setOnglet(cle)}
                        >
                            {libelle}
                        </button>
                    ))}
                </div>

                <input
                    type="search"
                    className="ms3-recherche-placements"
                    placeholder="Rechercher un animal, une famille, une note…"
                    value={recherche}
                    onChange={(e) => setRecherche(e.target.value)}
                />
            </div>

            {erreur && <Message type="erreur">{erreur}</Message>}
            {chargement && <p className="chargement" role="status">Chargement des placements…</p>}
            {!chargement && filtres.length === 0 && <Message>Aucun placement ne correspond à ce filtre.</Message>}

            {!chargement && filtres.length > 0 && (
                <ul className="ms3-liste-placements">
                    {filtres.map((p) => {
                        const animal = animaux[p.animalId]
                        const retard = estEnRetard(p)
                        const etatClasse = retard ? 'RETARD' : (p.issue ?? p.statut)
                        const badgeTexte = retard
                            ? 'En retard'
                            : (p.issue ? ISSUES[p.issue] : STATUTS[p.statut])
                        const duree = jours(p.dateDebut, p.dateFinReelle ?? today)

                        return (
                            <li key={p.id} className={`ms3-pl-ligne ${etatClasse}`}>
                                <div className="ms3-pl-animal">
                                    {animal?.photoUrl ? (
                                        <img src={animal.photoUrl} alt={animal.nom} className="ms3-pl-photo" />
                                    ) : (
                                        <div className="ms3-pl-photo vide" aria-hidden="true">🐾</div>
                                    )}
                                    <div>
                                        <Link to={`/animaux/${p.animalId}`} className="ms3-pl-nom">
                                            {animal?.nom ?? `Animal n°${p.animalId}`}
                                        </Link>
                                        <p className="note">
                                            {[animal?.espece && especeTexte(animal.espece), animal?.race].filter(Boolean).join(' · ') || `Réf. #${p.animalId}`}
                                        </p>
                                    </div>
                                </div>

                                <div className="ms3-pl-famille">
                                    <strong>{p.famille?.nom ?? 'Famille'}</strong>
                                    <p className="note">{[p.famille?.telephone, p.famille?.email].filter(Boolean).join(' · ')}</p>
                                </div>

                                <div className="ms3-pl-dates">
                                    <span className={`ms3-pl-badge ${etatClasse}`}>{badgeTexte}</span>
                                    <p className="note">
                                        {formatDate(p.dateDebut)} → {p.dateFinReelle ? formatDate(p.dateFinReelle) : formatDate(p.dateFinPrevue)}
                                        {' · '}{duree} j
                                    </p>
                                    {p.notes && <p className="note">Note : {p.notes}</p>}
                                </div>

                                <div className="actions ms3-pl-actions">
                                    <button
                                        type="button"
                                        className="bouton discret"
                                        disabled={pdfEnCours === p.id}
                                        onClick={() => ouvrirConvention(p.id)}
                                    >
                                        {pdfEnCours === p.id ? 'PDF…' : 'Convention PDF'}
                                    </button>

                                    {p.statut === 'EN_COURS' && (
                                        confirmation?.id === p.id ? (
                                            <>
                                                <button type="button" className="bouton danger" onClick={executerAction}>Confirmer</button>
                                                <button type="button" className="bouton discret" onClick={() => setConfirmation(null)}>Retour</button>
                                            </>
                                        ) : (
                                            <>
                                                <button type="button" className="bouton discret" onClick={() => setConfirmation({ id: p.id, action: 'terminer' })}>
                                                    Retour refuge
                                                </button>
                                                <button type="button" className="bouton discret" onClick={() => setConfirmation({ id: p.id, action: 'annuler' })}>
                                                    Annuler
                                                </button>
                                            </>
                                        )
                                    )}
                                </div>
                            </li>
                        )
                    })}
                </ul>
            )}

            {assistantOuvert && (
                <div className="ms3-voile" onClick={() => setAssistantOuvert(false)}>
                    <aside className="ms3-panneau" role="dialog" aria-label="Placer un animal" onClick={(e) => e.stopPropagation()}>
                        <div className="titre-rang">
                            <h2>Placer un animal</h2>
                            <button type="button" className="bouton discret" onClick={() => setAssistantOuvert(false)}>Fermer</button>
                        </div>
                        <Assistant enregistre={() => { setAssistantOuvert(false); setEssai((n) => n + 1) }} />
                    </aside>
                </div>
            )}
        </section>
    )
}