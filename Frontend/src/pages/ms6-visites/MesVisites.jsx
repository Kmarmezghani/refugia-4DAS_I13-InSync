// Page « Mes visites » (MS6) : voir ses visites réservées et les annuler.
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Maison from '../../components/Maison.jsx'
import Message from '../../components/Message.jsx'
import { ESPECES } from '../ms1-animaux/constantes.js'
import { dansCombienDeJours, debutCreneau, heureFr, jourFr, STATUTS_VISITE } from './constantes.js'
import './visites.css'

export default function MesVisites() {
    const { utilisateur } = useAuth()
    const [visites, setVisites] = useState([])
    const [creneaux, setCreneaux] = useState({})   // { 12: { date, heureDebut, ... } }
    const [animaux, setAnimaux] = useState({})     // { 5: { nom, photoPrincipale, ... } }
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)

    useEffect(() => {
        let actif = true

        // Tableau d'ids -> { id: résultat } pour les appels qui ont réussi.
        async function lire(ids, chemin) {
            const reponses = await Promise.allSettled(ids.map((id) => api(`${chemin}/${id}`)))
            const trouves = {}
            reponses.forEach((r, i) => { if (r.status === 'fulfilled' && r.value) trouves[ids[i]] = r.value })
            return trouves
        }

        async function charger() {
            setChargement(true)
            setErreur('')
            try {
                // 1) MS6 donne les visites du compte connecté (id Keycloak).
                const liste = await api(`/api/visites?visiteurId=${utilisateur.id}`)
                // 2) Une visite ne contient que des ids : on lit la date du créneau (MS6) et la photo de l'animal (MS1).
                const [c, a] = await Promise.all([
                    lire([...new Set(liste.map((v) => v.creneauId))], '/api/visites/creneaux'),
                    lire([...new Set(liste.map((v) => v.animalId))], '/api/animaux'),
                ])
                if (!actif) return
                setCreneaux(c)
                setAnimaux(a)
                setVisites(liste)
            } catch (e) {
                if (actif) setErreur(e.message)
            } finally {
                if (actif) setChargement(false)
            }
        }

        charger()
        return () => { actif = false }
    }, [utilisateur.id, essai])

    const debut = (v) => (creneaux[v.creneauId] ? debutCreneau(creneaux[v.creneauId]).getTime() : Infinity)
    const aVenir = visites.filter((v) => v.statut === 'CONFIRMEE').sort((a, b) => debut(a) - debut(b))
    const passees = visites.filter((v) => v.statut !== 'CONFIRMEE').sort((a, b) => debut(b) - debut(a))

    return (
        <>
            <header className="v-hero v-petit">
                <div className="v-hero-in">
                    <h1>Mes visites</h1>
                    <Link className="bouton clair" to="/visites">Réserver une visite</Link>
                </div>
            </header>

            <div className="page v-corps">
                {chargement && <p className="chargement" role="status">Chargement de vos visites…</p>}

                {!chargement && erreur && (
                    <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>{erreur}</Message>
                )}

                {!chargement && !erreur && visites.length === 0 && (
                    <Message action={<Link className="bouton" to="/visites">Voir les créneaux</Link>}>
                        Vous n'avez pas encore de visite. Choisissez un animal et un créneau pour commencer.
                    </Message>
                )}

                {!chargement && !erreur && aVenir.length > 0 && (
                    <section aria-labelledby="titre-a-venir">
                        <h2 id="titre-a-venir">À venir</h2>
                        <ul className="v-visites">
                            {aVenir.map((v) => (
                                <Visite key={v.id} visite={v} creneau={creneaux[v.creneauId]} animal={animaux[v.animalId]} apresAnnulation={() => setEssai((n) => n + 1)} />
                            ))}
                        </ul>
                    </section>
                )}

                {!chargement && !erreur && passees.length > 0 && (
                    <section aria-labelledby="titre-passees">
                        <h2 id="titre-passees">Passées et annulées</h2>
                        <ul className="v-visites">
                            {passees.map((v) => (
                                <Visite key={v.id} visite={v} creneau={creneaux[v.creneauId]} animal={animaux[v.animalId]} apresAnnulation={() => setEssai((n) => n + 1)} />
                            ))}
                        </ul>
                    </section>
                )}
            </div>
        </>
    )
}

// Une seule visite de la liste.
function Visite({ visite, creneau, animal, apresAnnulation }) {
    const [confirmation, setConfirmation] = useState(false)
    const [envoi, setEnvoi] = useState(false)
    const [erreur, setErreur] = useState('')

    // Même règle que MS6 : plus d'annulation moins de 24 h avant le début.
    const tropTard = creneau && Date.now() > debutCreneau(creneau).getTime() - 24 * 3600 * 1000
    const annulable = visite.statut === 'CONFIRMEE'
    const nom = visite.nomAnimal ?? animal?.nom ?? `Animal n° ${visite.animalId}`
    const espece = visite.espece ?? animal?.espece

    async function annuler() {
        setEnvoi(true)
        setErreur('')
        try {
            await api(`/api/visites/${visite.id}`, { methode: 'DELETE' })
            apresAnnulation()
        } catch (e) {
            setErreur(e.message)   // MS6 répond par exemple : « moins de 24 h avant son début »
            setConfirmation(false)
        } finally {
            setEnvoi(false)
        }
    }

    return (
        <li className={`v-visite ${visite.statut.toLowerCase()}`}>
            <Maison nom={nom} photo={animal?.photoPrincipale} />
            <div className="v-visite-corps">
                <h3>{nom}{espece && <span className="note"> · {ESPECES[espece] ?? espece}</span>}</h3>
                {creneau ? (
                    <p className="v-quand"><strong>{jourFr(creneau.date)}</strong>, de {heureFr(creneau.heureDebut)} à {heureFr(creneau.heureFin)}</p>
                ) : (
                    <p className="note">Créneau n° {visite.creneauId}</p>
                )}
                <p className="v-etat">
                    <span className={`v-pastille ${visite.statut.toLowerCase()}`}>{STATUTS_VISITE[visite.statut] ?? visite.statut}</span>
                    {annulable && creneau && dansCombienDeJours(creneau.date) && <span className="v-delai">{dansCombienDeJours(creneau.date)}</span>}
                </p>
                {visite.statut === 'ANNULEE' && visite.motifAnnulation && <p className="note">Motif : {visite.motifAnnulation}</p>}
                {annulable && tropTard && <p className="note">Annulation impossible moins de 24 h avant la visite. Contactez le refuge.</p>}
                {erreur && <p className="erreur-courte" role="alert">{erreur}</p>}
            </div>

            {annulable && !tropTard && (
                <div className="v-visite-action">
                    {!confirmation && (
                        <button className="bouton discret" onClick={() => setConfirmation(true)} aria-label={`Annuler la visite avec ${nom}`}>Annuler la visite</button>
                    )}
                    {confirmation && (
                        <div className="confirmation">
                            <p>Annuler la visite avec {nom} ?</p>
                            <button className="bouton danger" onClick={annuler} disabled={envoi}>{envoi ? 'Annulation…' : 'Oui, annuler'}</button>
                            <button className="bouton discret" onClick={() => setConfirmation(false)} disabled={envoi}>Garder la visite</button>
                        </div>
                    )}
                </div>
            )}
        </li>
    )
}
