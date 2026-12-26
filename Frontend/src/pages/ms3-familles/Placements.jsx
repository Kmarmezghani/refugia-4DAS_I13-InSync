// Les placements d'une famille : en cours, passés, et nouveau placement.
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { ESPECES } from '../ms1-animaux/constantes.js'

const STATUTS = { EN_COURS: 'En cours', TERMINE: 'Terminé', ANNULE: 'Annulé' }
const ISSUES = { RETOUR_AU_REFUGE: 'Retour au refuge', ADOPTION: 'Adoption', ANNULATION: 'Annulation' }
const aujourdhui = () => new Date().toLocaleDateString('en-CA') // format AAAA-MM-JJ
const date = (d) => (d ? new Date(d).toLocaleDateString('fr-FR') : '')

export default function Placements({ famille, apresChangement }) {
    const [placements, setPlacements] = useState([])
    const [noms, setNoms] = useState({})       // id de l'animal -> nom (vient de MS1)
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [demande, setDemande] = useState(null) // action à confirmer

    useEffect(() => {
        let actif = true
        api(`/api/familles/${famille.id}/placements`)
            .then(async (liste) => {
                // MS3 garde seulement animalId : on demande le nom à MS1.
                const paires = await Promise.all((liste ?? []).map((p) =>
                    api(`/api/animaux/${p.animalId}`)
                        .then((a) => [p.animalId, a.nom])
                        .catch(() => [p.animalId, `Animal n°${p.animalId}`])))
                if (!actif) return
                setNoms(Object.fromEntries(paires))
                setPlacements([...(liste ?? [])].sort((a, b) => b.id - a.id)) // récents d'abord
            })
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))
        return () => { actif = false }
    }, [famille.id])

    async function confirmer() {
        const { placement, action } = demande
        const adresse = action === 'terminer'
            ? `/api/placements/${placement.id}/terminer?issue=RETOUR_AU_REFUGE`
            : `/api/placements/${placement.id}/annuler`
        setErreur('')
        try {
            await api(adresse, { methode: 'PATCH' })
            apresChangement()
        } catch (e) {
            setErreur(e.message)
        }
        setDemande(null)
    }

    const peutAccueillir = famille.statut === 'ACTIVE' && famille.placesLibres > 0

    return (
        <div className="placements">
            {erreur && <Message type="erreur">{erreur}</Message>}
            {chargement && <p className="chargement" role="status">Chargement des placements…</p>}
            {!chargement && !erreur && placements.length === 0 && <p className="note">Aucun placement pour le moment.</p>}

            <ul>
                {placements.map((p) => (
                    <li key={p.id} className="placement">
                        <div>
                            <strong>{noms[p.animalId]}</strong> <span className="statut">{STATUTS[p.statut]}</span>
                            <p className="note">
                                Du {date(p.dateDebut)}
                                {p.dateFinReelle ? ` au ${date(p.dateFinReelle)}` : p.dateFinPrevue && `, fin prévue le ${date(p.dateFinPrevue)}`}
                                {p.issue && ` · ${ISSUES[p.issue]}`}
                                {p.notes && ` · ${p.notes}`}
                            </p>
                        </div>
                        {p.statut === 'EN_COURS' && (demande?.placement.id === p.id ? (
                            <div className="actions">
                                <button className="bouton danger" onClick={confirmer}>Confirmer</button>
                                <button className="bouton discret" onClick={() => setDemande(null)}>Retour</button>
                            </div>
                        ) : (
                            <div className="actions">
                                <button className="bouton discret" onClick={() => setDemande({ placement: p, action: 'terminer' })}>Retour au refuge</button>
                                <button className="bouton discret" onClick={() => setDemande({ placement: p, action: 'annuler' })}>Annuler (erreur)</button>
                            </div>
                        ))}
                    </li>
                ))}
            </ul>

            {peutAccueillir
                ? <NouveauPlacement famille={famille} enregistre={apresChangement} />
                : <p className="note">Nouveau placement impossible : famille inactive ou complète.</p>}
        </div>
    )
}

function NouveauPlacement({ famille, enregistre }) {
    const [animaux, setAnimaux] = useState([])
    const [animalId, setAnimalId] = useState('')
    const [dateDebut, setDateDebut] = useState(aujourdhui())
    const [dateFinPrevue, setDateFinPrevue] = useState('')
    const [notes, setNotes] = useState('')
    const [erreur, setErreur] = useState('')
    const [envoi, setEnvoi] = useState(false)

    // Seulement les animaux disponibles dont la famille accepte l'espèce.
    useEffect(() => {
        api('/api/animaux?statut=DISPONIBLE&size=100')
            .then((r) => setAnimaux((r?.content ?? []).filter((a) => famille.especesAcceptees?.includes(a.espece))))
            .catch((e) => setErreur(e.message))
    }, [famille.especesAcceptees])

    async function envoyer(evenement) {
        evenement.preventDefault()
        setEnvoi(true)
        setErreur('')
        try {
            await api('/api/placements', {
                methode: 'POST',
                corps: { animalId: Number(animalId), familleId: famille.id, dateDebut, dateFinPrevue: dateFinPrevue || null, notes },
            })
            enregistre()
        } catch (e) {
            setErreur(e.message)
            setEnvoi(false)
        }
    }

    return (
        <form className="formulaire" onSubmit={envoyer}>
            <fieldset>
                <legend>Placer un animal</legend>
                <label className="champ">
                    Animal disponible
                    <select required value={animalId} onChange={(e) => setAnimalId(e.target.value)}>
                        <option value="">Choisir…</option>
                        {animaux.map((a) => <option key={a.id} value={a.id}>{a.nom} ({ESPECES[a.espece] ?? a.espece})</option>)}
                    </select>
                </label>
                <label className="champ">
                    Date de début
                    <input type="date" required value={dateDebut} onChange={(e) => setDateDebut(e.target.value)} />
                </label>
                <label className="champ">
                    Date de fin prévue
                    <input type="date" required min={dateDebut} value={dateFinPrevue} onChange={(e) => setDateFinPrevue(e.target.value)} />
                </label>
                <label className="champ">
                    Notes
                    <textarea rows="2" value={notes} onChange={(e) => setNotes(e.target.value)} />
                </label>
            </fieldset>
            {erreur && <Message type="erreur">{erreur}</Message>}
            <button className="bouton" disabled={envoi}>{envoi ? 'Enregistrement…' : 'Placer'}</button>
        </form>
    )
}