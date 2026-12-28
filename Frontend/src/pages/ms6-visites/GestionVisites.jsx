// Page « Gestion des visites » (MS6, personnel) : créneaux, visites réservées, événements.
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Message from '../../components/Message.jsx'
import { ESPECES } from '../ms1-animaux/constantes.js'
import { debutCreneau, heureFr, jourFr, STATUTS_VISITE, TYPES_EVENEMENT } from './constantes.js'
import './visites.css'

export default function GestionVisites() {
    const [onglet, setOnglet] = useState('creneaux')
    return (
        <>
            <header className="v-hero v-petit">
                <div className="v-hero-in">
                    <h1>Gestion des visites</h1>
                    <div className="v-onglets" role="group" aria-label="Choisir une rubrique">
                        <button aria-pressed={onglet === 'creneaux'} onClick={() => setOnglet('creneaux')}>Créneaux</button>
                        <button aria-pressed={onglet === 'visites'} onClick={() => setOnglet('visites')}>Visites réservées</button>
                        <button aria-pressed={onglet === 'evenements'} onClick={() => setOnglet('evenements')}>Événements</button>
                    </div>
                </div>
            </header>
            <div className="page v-corps v-gestion">
                {onglet === 'creneaux' && <GestionCreneaux />}
                {onglet === 'visites' && <GestionReservations />}
                {onglet === 'evenements' && <GestionEvenements />}
            </div>
        </>
    )
}

// Les inscriptions et les visites contiennent l'id Keycloak : on va chercher le nom dans MS8.
const nomsConnus = new Map()
function Personne({ id }) {
    const [nom, setNom] = useState(nomsConnus.get(id) ?? '')
    useEffect(() => {
        if (nomsConnus.has(id)) return
        let actif = true
        api(`/api/utilisateurs/keycloak/${id}`)
            .then((u) => {
                const texte = `${u.prenom ?? ''} ${u.nom ?? ''}`.trim() || u.email
                if (texte) { nomsConnus.set(id, texte); if (actif) setNom(texte) }
            })
            .catch(() => {})
        return () => { actif = false }
    }, [id])
    return <span title={id}>{nom || `Compte ${String(id).slice(0, 8)}…`}</span>
}

function demain() {
    const d = new Date()
    d.setDate(d.getDate() + 1)
    return d.toISOString().slice(0, 10)
}

// ---------- Créneaux ----------

function GestionCreneaux() {
    const [creneaux, setCreneaux] = useState([])
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)
    const [resultat, setResultat] = useState(null)
    const [aSupprimer, setASupprimer] = useState(null)

    const [lot, setLot] = useState(true)
    const [date, setDate] = useState(demain())
    const [debut, setDebut] = useState('09:00')
    const [fin, setFin] = useState('12:00')
    const [duree, setDuree] = useState(30)
    const [capacite, setCapacite] = useState(2)
    const [envoi, setEnvoi] = useState(false)

    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')
        api('/api/visites/creneaux')
            .then((l) => actif && setCreneaux(l ?? []))
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))
        return () => { actif = false }
    }, [essai])

    async function creer(e) {
        e.preventDefault()
        setEnvoi(true)
        setResultat(null)
        const corps = { date, heureDebut: `${debut}:00`, heureFin: `${fin}:00`, capacite: Number(capacite) }
        if (lot) corps.dureeMinutes = Number(duree)
        try {
            const cree = await api(lot ? '/api/visites/creneaux/lot' : '/api/visites/creneaux', { methode: 'POST', corps })
            const n = Array.isArray(cree) ? cree.length : 1
            setResultat({ type: 'succes', texte: `${n} créneau${n > 1 ? 'x' : ''} créé${n > 1 ? 's' : ''}.` })
            setEssai((x) => x + 1)
        } catch (err) {
            setResultat({ type: 'erreur', texte: err.message })
        } finally {
            setEnvoi(false)
        }
    }

    async function supprimer(id) {
        setResultat(null)
        try {
            await api(`/api/visites/creneaux/${id}`, { methode: 'DELETE' })
            setResultat({ type: 'succes', texte: 'Créneau supprimé. Les visites réservées dessus ont été annulées.' })
            setASupprimer(null)
            setEssai((x) => x + 1)
        } catch (err) {
            setResultat({ type: 'erreur', texte: err.message })
            setASupprimer(null)
        }
    }

    const parJour = {}
    creneaux.forEach((c) => { (parJour[c.date] ??= []).push(c) })

    return (
        <>
            <form className="formulaire" onSubmit={creer}>
                <fieldset>
                    <legend>Ajouter des créneaux</legend>
                    <div className="choix" role="radiogroup" aria-label="Type d'ajout">
                        <label><input type="radio" name="mode" checked={lot} onChange={() => setLot(true)} /> Plusieurs créneaux (la plage est découpée)</label>
                        <label><input type="radio" name="mode" checked={!lot} onChange={() => setLot(false)} /> Un seul créneau</label>
                    </div>
                    <div className="deux-colonnes">
                        <label className="champ">Date
                            <input type="date" value={date} min={demain()} onChange={(e) => setDate(e.target.value)} required />
                        </label>
                        <label className="champ">Places par créneau
                            <input type="number" min="1" value={capacite} onChange={(e) => setCapacite(e.target.value)} required />
                        </label>
                        <label className="champ">Début
                            <input type="time" value={debut} onChange={(e) => setDebut(e.target.value)} required />
                        </label>
                        <label className="champ">Fin
                            <input type="time" value={fin} onChange={(e) => setFin(e.target.value)} required />
                        </label>
                        {lot && (
                            <label className="champ">Durée d'un créneau (minutes)
                                <input type="number" min="5" step="5" value={duree} onChange={(e) => setDuree(e.target.value)} required />
                            </label>
                        )}
                    </div>
                </fieldset>
                <button className="bouton" disabled={envoi}>{envoi ? 'Création…' : 'Créer'}</button>
            </form>

            {resultat && <Message type={resultat.type}>{resultat.texte}</Message>}

            <h2 className="v-jour-titre">Créneaux ouverts</h2>
            {chargement && <p className="chargement" role="status">Chargement…</p>}
            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>{erreur}</Message>
            )}
            {!chargement && !erreur && creneaux.length === 0 && <p>Aucun créneau ouvert. Les créneaux complets ou passés ne sont pas listés.</p>}

            {!chargement && !erreur && Object.entries(parJour).map(([jour, liste]) => (
                <div key={jour}>
                    <h3 className="v-jour-titre">{jourFr(jour)}</h3>
                    <ul className="v-grille">
                        {liste.map((c) => (
                            <li key={c.id}>
                                <span className="v-heure-grosse">{heureFr(c.heureDebut)} – {heureFr(c.heureFin)}</span>
                                <span className="note">{c.placesRestantes} / {c.capacite} places libres</span>
                                {aSupprimer !== c.id && (
                                    <button className="bouton discret" onClick={() => setASupprimer(c.id)}>Supprimer</button>
                                )}
                                {aSupprimer === c.id && (
                                    <div className="confirmation">
                                        <p>Supprimer ce créneau ? Les visites réservées seront annulées.</p>
                                        <button className="bouton danger" onClick={() => supprimer(c.id)}>Oui, supprimer</button>
                                        <button className="bouton discret" onClick={() => setASupprimer(null)}>Garder</button>
                                    </div>
                                )}
                            </li>
                        ))}
                    </ul>
                </div>
            ))}
        </>
    )
}

// ---------- Visites réservées ----------

function GestionReservations() {
    const [visites, setVisites] = useState([])
    const [creneaux, setCreneaux] = useState({})
    const [filtre, setFiltre] = useState('CONFIRMEE')
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)
    const [resultat, setResultat] = useState(null)
    const [annulation, setAnnulation] = useState(null)   // id de la visite en cours d'annulation
    const [motif, setMotif] = useState('')

    useEffect(() => {
        let actif = true
        async function charger() {
            setChargement(true)
            setErreur('')
            try {
                const liste = await api('/api/visites')
                const ids = [...new Set(liste.map((v) => v.creneauId))]
                const reps = await Promise.allSettled(ids.map((id) => api(`/api/visites/creneaux/${id}`)))
                if (!actif) return
                const trouves = {}
                reps.forEach((r, i) => { if (r.status === 'fulfilled' && r.value) trouves[ids[i]] = r.value })
                setCreneaux(trouves)
                setVisites(liste)
            } catch (e) {
                if (actif) setErreur(e.message)
            } finally {
                if (actif) setChargement(false)
            }
        }
        charger()
        return () => { actif = false }
    }, [essai])

    async function agir(chemin, methode, message) {
        setResultat(null)
        try {
            await api(chemin, { methode })
            setResultat({ type: 'succes', texte: message })
            setAnnulation(null)
            setMotif('')
            setEssai((x) => x + 1)
        } catch (e) {
            setResultat({ type: 'erreur', texte: e.message })
        }
    }

    const trier = (v) => (creneaux[v.creneauId] ? debutCreneau(creneaux[v.creneauId]).getTime() : Infinity)
    const affichees = visites.filter((v) => !filtre || v.statut === filtre).sort((a, b) => trier(a) - trier(b))

    return (
        <>
            <label className="filtre">
                Statut
                <select value={filtre} onChange={(e) => setFiltre(e.target.value)}>
                    <option value="">Toutes</option>
                    {Object.entries(STATUTS_VISITE).map(([valeur, texte]) => <option key={valeur} value={valeur}>{texte}</option>)}
                </select>
            </label>

            {resultat && <Message type={resultat.type}>{resultat.texte}</Message>}
            {chargement && <p className="chargement" role="status">Chargement des visites…</p>}
            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>{erreur}</Message>
            )}
            {!chargement && !erreur && affichees.length === 0 && <p>Aucune visite avec ce statut.</p>}

            {!chargement && !erreur && affichees.length > 0 && (
                <ul className="v-liste-visites">
                    {affichees.map((v) => {
                        const c = creneaux[v.creneauId]
                        return (
                            <li key={v.id}>
                                <h2>{v.nomAnimal ?? `Animal n° ${v.animalId}`}{v.espece && <span className="note"> · {ESPECES[v.espece] ?? v.espece}</span>}</h2>
                                <p>
                                    {c ? <strong>{jourFr(c.date)}, de {heureFr(c.heureDebut)} à {heureFr(c.heureFin)}</strong> : <span className="note">Créneau n° {v.creneauId}</span>}
                                </p>
                                <p className="note">Visiteur : <Personne id={v.visiteurId} /></p>
                                <span className={`v-pastille ${v.statut.toLowerCase()}`}>{STATUTS_VISITE[v.statut] ?? v.statut}</span>
                                {v.statut === 'ANNULEE' && v.motifAnnulation && <p className="note">Motif : {v.motifAnnulation}</p>}

                                {v.statut === 'CONFIRMEE' && annulation !== v.id && (
                                    <div className="confirmation">
                                        <button className="bouton" onClick={() => agir(`/api/visites/${v.id}/effectuee`, 'PATCH', 'Visite marquée comme effectuée.')}>Marquer effectuée</button>
                                        <button className="bouton discret" onClick={() => setAnnulation(v.id)}>Annuler</button>
                                    </div>
                                )}
                                {annulation === v.id && (
                                    <div className="confirmation">
                                        <p>Annuler cette visite ?</p>
                                        <label className="v-champ-motif">Motif (facultatif)
                                            <input type="text" value={motif} onChange={(e) => setMotif(e.target.value)} />
                                        </label>
                                        <button className="bouton danger" onClick={() => agir(`/api/visites/${v.id}${motif.trim() ? `?motif=${encodeURIComponent(motif.trim())}` : ''}`, 'DELETE', 'Visite annulée.')}>Oui, annuler</button>
                                        <button className="bouton discret" onClick={() => { setAnnulation(null); setMotif('') }}>Garder</button>
                                    </div>
                                )}
                            </li>
                        )
                    })}
                </ul>
            )}
        </>
    )
}

// ---------- Événements ----------

function GestionEvenements() {
    const { aLeRole } = useAuth()
    const estAdmin = aLeRole('ADMIN')   // seul l'administrateur annule un événement
    const [evenements, setEvenements] = useState([])
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)
    const [resultat, setResultat] = useState(null)
    const [ouvert, setOuvert] = useState(null)   // événement dont on affiche les inscrits

    const [titre, setTitre] = useState('')
    const [type, setType] = useState('JOURNEE_ADOPTION')
    const [description, setDescription] = useState('')
    const [dateHeure, setDateHeure] = useState(`${demain()}T10:00`)
    const [lieu, setLieu] = useState('')
    const [capacite, setCapacite] = useState(20)
    const [envoi, setEnvoi] = useState(false)

    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')
        api('/api/evenements')
            .then((l) => actif && setEvenements([...(l ?? [])].sort((a, b) => b.date.localeCompare(a.date))))
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))
        return () => { actif = false }
    }, [essai])

    async function creer(e) {
        e.preventDefault()
        setEnvoi(true)
        setResultat(null)
        try {
            await api('/api/evenements', {
                methode: 'POST',
                corps: { titre: titre.trim(), type, description: description.trim() || null, date: `${dateHeure}:00`, lieu: lieu.trim(), capacite: Number(capacite) },
            })
            setResultat({ type: 'succes', texte: 'Événement créé.' })
            setTitre(''); setDescription(''); setLieu('')
            setEssai((x) => x + 1)
        } catch (err) {
            setResultat({ type: 'erreur', texte: err.message })
        } finally {
            setEnvoi(false)
        }
    }

    async function annuler(id) {
        setResultat(null)
        try {
            await api(`/api/evenements/${id}/annuler`, { methode: 'PATCH' })
            setResultat({ type: 'succes', texte: 'Événement annulé.' })
            setEssai((x) => x + 1)
        } catch (err) {
            setResultat({ type: 'erreur', texte: err.message })
        }
    }

    return (
        <>
            <form className="formulaire" onSubmit={creer}>
                <fieldset>
                    <legend>Créer un événement</legend>
                    <label className="champ">Titre
                        <input type="text" value={titre} onChange={(e) => setTitre(e.target.value)} required />
                    </label>
                    <div className="deux-colonnes">
                        <label className="champ">Type
                            <select value={type} onChange={(e) => setType(e.target.value)}>
                                {Object.entries(TYPES_EVENEMENT).map(([valeur, texte]) => <option key={valeur} value={valeur}>{texte}</option>)}
                            </select>
                        </label>
                        <label className="champ">Date et heure
                            <input type="datetime-local" value={dateHeure} onChange={(e) => setDateHeure(e.target.value)} required />
                        </label>
                        <label className="champ">Lieu
                            <input type="text" value={lieu} onChange={(e) => setLieu(e.target.value)} required />
                        </label>
                        <label className="champ">Places
                            <input type="number" min="1" value={capacite} onChange={(e) => setCapacite(e.target.value)} required />
                        </label>
                    </div>
                    <label className="champ">Description (facultatif)
                        <textarea rows="3" value={description} onChange={(e) => setDescription(e.target.value)} />
                    </label>
                </fieldset>
                <button className="bouton" disabled={envoi}>{envoi ? 'Création…' : "Créer l'événement"}</button>
            </form>

            {resultat && <Message type={resultat.type}>{resultat.texte}</Message>}

            <h2 className="v-jour-titre">Tous les événements</h2>
            {chargement && <p className="chargement" role="status">Chargement…</p>}
            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>{erreur}</Message>
            )}
            {!chargement && !erreur && evenements.length === 0 && <p>Aucun événement pour le moment.</p>}

            {!chargement && !erreur && evenements.length > 0 && (
                <ul className="v-liste-evt">
                    {evenements.map((e) => (
                        <li key={e.id}>
                            <span className="v-pastille">{TYPES_EVENEMENT[e.type] ?? e.type}</span>
                            <h2>{e.titre}</h2>
                            <p className="infos">
                                <span>{new Date(e.date).toLocaleString('fr-FR', { dateStyle: 'full', timeStyle: 'short' })}</span>
                                <span>{e.lieu}</span>
                                <span>{e.capacite - e.placesRestantes} / {e.capacite} inscrits</span>
                            </p>
                            {e.statut === 'ANNULE' && <span className="v-pastille annulee">Annulé</span>}
                            <div className="confirmation">
                                <button className="bouton discret" onClick={() => setOuvert(ouvert === e.id ? null : e.id)} aria-expanded={ouvert === e.id}>
                                    {ouvert === e.id ? 'Masquer les inscrits' : 'Voir les inscrits'}
                                </button>
                                {estAdmin && e.statut !== 'ANNULE' && (
                                    <button className="bouton discret" onClick={() => annuler(e.id)}>Annuler l'événement</button>
                                )}
                            </div>
                            {ouvert === e.id && <Inscrits evenementId={e.id} apres={() => setEssai((x) => x + 1)} />}
                        </li>
                    ))}
                </ul>
            )}
        </>
    )
}

const STATUTS_INSCRIPTION = { INSCRIT: 'Inscrit', EN_ATTENTE: "Liste d'attente", ANNULEE: 'Annulée' }

function Inscrits({ evenementId, apres }) {
    const [liste, setListe] = useState(null)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)

    useEffect(() => {
        let actif = true
        api(`/api/evenements/${evenementId}/inscriptions`)
            .then((l) => actif && setListe(l ?? []))
            .catch((e) => actif && setErreur(e.message))
        return () => { actif = false }
    }, [evenementId, essai])

    async function retirer(id) {
        try {
            await api(`/api/evenements/${evenementId}/inscriptions/${id}`, { methode: 'DELETE' })
            setEssai((x) => x + 1)
            apres()
        } catch (e) {
            setErreur(e.message)
        }
    }

    if (erreur) return <p className="erreur-courte" role="alert">{erreur}</p>
    if (!liste) return <p className="chargement" role="status">Chargement des inscrits…</p>
    if (liste.length === 0) return <p className="note">Personne n'est inscrit pour le moment.</p>
    return (
        <ul className="v-inscrits">
            {liste.map((i) => (
                <li key={i.id}>
                    <Personne id={i.participantId} />
                    <span className="v-pastille">{STATUTS_INSCRIPTION[i.statut] ?? i.statut}</span>
                    {i.statut !== 'ANNULEE' && <button className="bouton discret" onClick={() => retirer(i.id)}>Retirer</button>}
                </li>
            ))}
        </ul>
    )
}
