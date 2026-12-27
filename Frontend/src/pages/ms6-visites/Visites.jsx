// Page publique « Visites et événements » (MS6) : réserver une visite, s'inscrire à un événement.
import { useEffect, useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Maison from '../../components/Maison.jsx'
import Message from '../../components/Message.jsx'
import { ESPECES } from '../ms1-animaux/constantes.js'
import Places from './Places.jsx'
import { heureFr, jourCourt, jourFr, TYPES_EVENEMENT } from './constantes.js'
import './visites.css'

export default function Visites() {
    const [onglet, setOnglet] = useState('visites')
    const [prochaine, setProchaine] = useState(null)   // le premier créneau libre, affiché dans le bandeau

    return (
        <>
            <header className="v-hero">
                <div className="v-hero-in">
                    <h1>Venez les rencontrer.</h1>
                    <p>Réservez une visite d'une demi-heure avec l'animal qui vous attire, ou rejoignez un événement du refuge.</p>
                    {prochaine && (
                        <p className="v-prochaine">
                            Prochaine visite libre
                            <strong>{jourFr(prochaine.date)}, {heureFr(prochaine.heureDebut)}</strong>
                        </p>
                    )}
                    <div className="v-onglets" role="group" aria-label="Choisir une rubrique">
                        <button aria-pressed={onglet === 'visites'} onClick={() => setOnglet('visites')}>Visiter un animal</button>
                        <button aria-pressed={onglet === 'evenements'} onClick={() => setOnglet('evenements')}>Événements à venir</button>
                    </div>
                </div>
            </header>

            <div className="page v-corps">
                {onglet === 'visites' ? <Reservation surCreneaux={(liste) => setProchaine(liste[0] ?? null)} /> : <Evenements />}
            </div>
        </>
    )
}

// ---------- Onglet 1 : réserver une visite ----------

function Reservation({ surCreneaux }) {
    const { etat, connecte, aLeRole, seConnecter } = useAuth()
    const estPersonnel = aLeRole('PERSONNEL') || aLeRole('ADMIN')
    const [parametres] = useSearchParams()   // /visites?animal=5 choisit l'animal à l'avance

    const [creneaux, setCreneaux] = useState([])
    const [animaux, setAnimaux] = useState([])
    const [animalId, setAnimalId] = useState(parametres.get('animal') ?? '')
    const [jour, setJour] = useState('')
    const [creneauId, setCreneauId] = useState(null)
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)
    const [envoi, setEnvoi] = useState(false)
    const [echec, setEchec] = useState('')
    const [reserve, setReserve] = useState(null)   // { animal, creneau } une fois la visite réservée

    // MS6 donne les créneaux qui ont encore de la place (public).
    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')
        api('/api/visites/creneaux')
            .then((liste) => {
                if (!actif) return
                setCreneaux(liste ?? [])
                surCreneaux(liste ?? [])
            })
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))
        return () => { actif = false }
    }, [essai])

    // MS1 donne les animaux : seuls les DISPONIBLES peuvent être visités.
    useEffect(() => {
        let actif = true
        api('/api/animaux?page=0&size=100')
            .then((page) => actif && setAnimaux((page?.content ?? []).filter((a) => a.statut === 'DISPONIBLE')))
            .catch(() => actif && setAnimaux([]))
        return () => { actif = false }
    }, [])

    // Les créneaux regroupés par jour.
    const jours = useMemo(() => {
        const parJour = new Map()
        creneaux.forEach((c) => { if (!parJour.has(c.date)) parJour.set(c.date, []); parJour.get(c.date).push(c) })
        return [...parJour.entries()].map(([date, liste]) => ({ date, liste }))
    }, [creneaux])

    // Le premier jour est choisi d'avance ; si le jour choisi n'a plus de place, on revient au premier.
    useEffect(() => {
        if (jours.length === 0) return
        if (!jours.some((j) => j.date === jour)) { setJour(jours[0].date); setCreneauId(null) }
    }, [jours])

    const animal = animaux.find((a) => String(a.id) === String(animalId))
    const heures = jours.find((j) => j.date === jour)?.liste ?? []
    const creneau = heures.find((c) => c.id === creneauId)
    const pret = Boolean(animal && creneau)

    async function reserver() {
        setEnvoi(true)
        setEchec('')
        try {
            // Pas de visiteurId : MS6 prend l'identité dans le jeton de connexion.
            await api('/api/visites', { methode: 'POST', corps: { animalId: Number(animalId), creneauId: creneau.id } })
            setReserve({ animal, creneau })
            setCreneauId(null)
            setEssai((n) => n + 1)   // les places restantes ont changé
        } catch (e) {
            setEchec(e.message)
        } finally {
            setEnvoi(false)
        }
    }

    if (estPersonnel) {
        return (
            <Message action={<Link className="bouton" to="/gestion/visites">Gérer les visites</Link>}>
                Compte du personnel : les réservations sont réservées aux visiteurs. Vous pouvez créer les créneaux et suivre les visites.
            </Message>
        )
    }

    return (
        <div className="v-reservation">
            <div className="v-etapes">
                <section className="v-etape" aria-labelledby="q-animal">
                    <h2 id="q-animal">Qui voulez-vous rencontrer ?</h2>
                    {animaux.length === 0 && <p className="note">Aucun animal n'est disponible pour une visite pour le moment.</p>}
                    <div className="v-animaux" role="radiogroup" aria-labelledby="q-animal">
                        {animaux.map((a) => (
                            <label key={a.id} className="v-animal">
                                <input type="radio" name="animal" value={a.id} checked={String(a.id) === String(animalId)}
                                       onChange={() => { setAnimalId(String(a.id)); setReserve(null) }} />
                                <span className="v-halo"><Maison nom={a.nom} photo={a.photoPrincipale} /></span>
                                <b>{a.nom}</b>
                                <small>{ESPECES[a.espece] ?? a.espece}</small>
                            </label>
                        ))}
                    </div>
                </section>

                <section className="v-etape" aria-labelledby="q-jour">
                    <h2 id="q-jour">Quel jour ?</h2>
                    {chargement && <p className="chargement" role="status">Chargement des créneaux…</p>}
                    {!chargement && erreur && (
                        <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>{erreur}</Message>
                    )}
                    {!chargement && !erreur && jours.length === 0 && (
                        <p className="note">Aucun créneau libre pour le moment. Revenez bientôt : le refuge en ouvre régulièrement.</p>
                    )}
                    {jours.length > 0 && (
                        <div className="v-jours">
                            {jours.map(({ date, liste }) => {
                                const j = jourCourt(date)
                                return (
                                    <button key={date} className="v-jour" aria-pressed={date === jour}
                                            aria-label={`${jourFr(date)}, ${liste.length} créneau${liste.length > 1 ? 'x' : ''}`}
                                            onClick={() => { setJour(date); setCreneauId(null); setReserve(null) }}>
                                        <span className="v-toit"><small>{j.semaine}</small><b>{j.numero}</b></span>
                                        <span className="note">{j.mois} · {liste.length} créneau{liste.length > 1 ? 'x' : ''}</span>
                                    </button>
                                )
                            })}
                        </div>
                    )}
                </section>

                {heures.length > 0 && (
                    <section className="v-etape" aria-labelledby="q-heure">
                        <h2 id="q-heure">À quelle heure ?</h2>
                        <div className="v-heures">
                            {heures.map((c) => (
                                <button key={c.id} className="v-heure" aria-pressed={c.id === creneauId}
                                        onClick={() => { setCreneauId(c.id); setReserve(null) }}>
                                    <b>{heureFr(c.heureDebut)}</b>
                                    <span className="note">jusqu'à {heureFr(c.heureFin)}</span>
                                    <Places libres={c.placesRestantes} capacite={c.capacite} />
                                </button>
                            ))}
                        </div>
                    </section>
                )}
            </div>

            <aside className="v-carte" aria-live="polite" aria-label="Ma visite">
                {reserve ? (
                    <div className="v-ok">
                        <svg viewBox="0 0 52 52" width="64" height="64" aria-hidden="true">
                            <circle cx="26" cy="26" r="24" fill="none" stroke="currentColor" strokeWidth="3" />
                            <path d="M15 27l8 8 15-17" fill="none" stroke="currentColor" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
                        </svg>
                        <h2>C'est réservé !</h2>
                        <p>{reserve.animal.nom} vous attend {jourFr(reserve.creneau.date)} à {heureFr(reserve.creneau.heureDebut)}.</p>
                        <Link className="bouton" to="/mes-visites">Voir mes visites</Link>
                        <button className="bouton discret" onClick={() => setReserve(null)}>Réserver une autre visite</button>
                    </div>
                ) : (
                    <>
                        <div className="v-carte-tete">
                            <Maison nom={animal?.nom ?? '?'} photo={animal?.photoPrincipale} />
                            <div>
                                <h2>{animal ? animal.nom : 'Ma visite'}</h2>
                                <p className="note">{animal ? [ESPECES[animal.espece] ?? animal.espece, animal.race].filter(Boolean).join(', ') : 'Choisissez un animal'}</p>
                            </div>
                        </div>
                        <dl>
                            <div><dt>Jour</dt><dd>{jour ? jourFr(jour) : '—'}</dd></div>
                            <div><dt>Heure</dt><dd>{creneau ? `${heureFr(creneau.heureDebut)} – ${heureFr(creneau.heureFin)}` : 'à choisir'}</dd></div>
                        </dl>
                        {echec && <p className="erreur-courte" role="alert">{echec}</p>}
                        {connecte ? (
                            <button className="bouton" onClick={reserver} disabled={!pret || envoi}>{envoi ? 'Réservation…' : 'Réserver cette visite'}</button>
                        ) : (
                            <>
                                <button className="bouton" onClick={() => seConnecter()} disabled={etat !== 'pret'}>Se connecter pour réserver</button>
                                <p className="note">Pas encore de compte ? <Link to="/inscription">Créer un compte</Link></p>
                            </>
                        )}
                    </>
                )}
            </aside>
        </div>
    )
}

// ---------- Onglet 2 : les événements ----------

function Evenements() {
    const { etat, connecte, utilisateur, aLeRole, seConnecter } = useAuth()
    const estPersonnel = aLeRole('PERSONNEL') || aLeRole('ADMIN')
    const [evenements, setEvenements] = useState([])
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)
    const [envoi, setEnvoi] = useState(null)     // id de l'événement en cours d'inscription
    const [inscrit, setInscrit] = useState({})   // { 3: { id: 12, statut: 'INSCRIT' } }
    const [relecture, setRelecture] = useState(0)
    const [resultat, setResultat] = useState(null)

    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')
        api('/api/evenements?aVenir=true')
            .then((liste) => actif && setEvenements([...(liste ?? [])].sort((a, b) => a.date.localeCompare(b.date))))
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))
        return () => { actif = false }
    }, [essai])

    // MS6 sait à quels événements ce compte est déjà inscrit : on l'affiche dès l'ouverture de la page.
    useEffect(() => {
        if (!connecte || estPersonnel) return
        let actif = true
        api('/api/evenements/mes-inscriptions')
            .then((liste) => {
                if (!actif) return
                const m = {}
                ;(liste ?? []).forEach((i) => { m[i.evenementId] = { id: i.id, statut: i.statut } })
                setInscrit(m)
            })
            .catch(() => {})
        return () => { actif = false }
    }, [connecte, estPersonnel, relecture])

    async function seDesinscrire(evenement) {
        setEnvoi(evenement.id)
        setResultat(null)
        try {
            await api(`/api/evenements/${evenement.id}/inscriptions/${inscrit[evenement.id].id}`, { methode: 'DELETE' })
            setResultat({ type: 'succes', texte: `Votre inscription à « ${evenement.titre} » est annulée.` })
            setRelecture((n) => n + 1)
            setEssai((n) => n + 1)
        } catch (e) {
            setResultat({ type: 'erreur', texte: e.message })
        } finally {
            setEnvoi(null)
        }
    }

    async function sInscrire(evenement) {
        setEnvoi(evenement.id)
        setResultat(null)
        try {
            const inscription = await api(`/api/evenements/${evenement.id}/inscriptions`, {
                methode: 'POST',
                corps: { participantId: utilisateur.id },
            })
            setInscrit((m) => ({ ...m, [evenement.id]: { id: inscription.id, statut: inscription.statut } }))
            setResultat({
                type: 'succes',
                texte: inscription.statut === 'EN_ATTENTE'
                    ? `L'événement est complet : vous êtes sur la liste d'attente pour « ${evenement.titre} ».`
                    : `Vous êtes inscrit à « ${evenement.titre} ».`,
            })
            setEssai((n) => n + 1)
        } catch (e) {
            setResultat({ type: 'erreur', texte: e.message })
            if (e.status === 409) setRelecture((n) => n + 1)   // déjà inscrit : on remet l'écran à jour
        } finally {
            setEnvoi(null)
        }
    }

    return (
        <>
            {!connecte && (
                <Message action={<button className="bouton" onClick={() => seConnecter()} disabled={etat !== 'pret'}>Se connecter</button>}>
                    Connectez-vous pour vous inscrire à un événement.
                </Message>
            )}
            {connecte && estPersonnel && (
                <Message action={<Link className="bouton" to="/gestion/visites">Gérer les événements</Link>}>
                    Compte du personnel : les inscriptions sont réservées aux visiteurs.
                </Message>
            )}
            {resultat && <Message type={resultat.type}>{resultat.texte}</Message>}

            {chargement && <p className="chargement" role="status">Chargement des événements…</p>}
            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>{erreur}</Message>
            )}
            {!chargement && !erreur && evenements.length === 0 && (
                <p className="note">Aucun événement n'est prévu pour le moment. Les prochains seront annoncés ici.</p>
            )}

            {!chargement && !erreur && evenements.length > 0 && (
                <ul className="v-evts">
                    {evenements.map((e) => {
                        const date = new Date(e.date)
                        const annule = e.statut === 'ANNULE'
                        const complet = e.placesRestantes <= 0
                        return (
                            <li key={e.id} className={annule ? 'v-evt annule' : 'v-evt'}>
                                <time className="v-evt-date" dateTime={e.date}>
                                    <small>{date.toLocaleDateString('fr-FR', { weekday: 'short' })}</small>
                                    <b>{date.getDate()}</b>
                                    <span>{date.toLocaleDateString('fr-FR', { month: 'long' })}</span>
                                </time>
                                <div className="v-evt-corps">
                                    <span className={`v-pastille ${e.type === 'ATELIER' ? 'atelier' : 'adoption'}`}>{TYPES_EVENEMENT[e.type] ?? e.type}</span>
                                    <h2>{e.titre}</h2>
                                    <p className="note">{date.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })} · {e.lieu}</p>
                                    {e.description && <p>{e.description}</p>}
                                </div>
                                <div className="v-evt-cote">
                                    {!annule && <Places libres={Math.max(e.placesRestantes, 0)} capacite={e.capacite} />}
                                    {annule && <span className="v-pastille annulee">Événement annulé</span>}
                                    {!annule && connecte && !estPersonnel && inscrit[e.id] && (
                                        <>
                                            <span className="v-pastille confirmee">{inscrit[e.id].statut === 'EN_ATTENTE' ? "Sur liste d'attente" : 'Vous êtes inscrit'}</span>
                                            <button className="bouton discret" onClick={() => seDesinscrire(e)} disabled={envoi !== null}>
                                                {envoi === e.id ? 'Annulation…' : 'Se désinscrire'}
                                            </button>
                                        </>
                                    )}
                                    {!annule && connecte && !estPersonnel && !inscrit[e.id] && (
                                        <button className="bouton" onClick={() => sInscrire(e)} disabled={envoi !== null}>
                                            {envoi === e.id ? 'Inscription…' : complet ? "Rejoindre la liste d'attente" : "S'inscrire"}
                                        </button>
                                    )}
                                </div>
                            </li>
                        )
                    })}
                </ul>
            )}
        </>
    )
}
