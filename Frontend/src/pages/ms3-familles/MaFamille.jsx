// Page « Ma famille » : une famille d'accueil consulte son dossier (lecture seule).
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { ESPECES } from '../ms1-animaux/constantes.js'
import './familles.css'

const STATUTS = { EN_COURS: 'En cours', TERMINE: 'Terminé', ANNULE: 'Annulé' }
const date = (d) => (d ? new Date(d).toLocaleDateString('fr-FR') : '')

export default function MaFamille() {
    const [famille, setFamille] = useState(null)
    const [placements, setPlacements] = useState([])
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState(null)

    useEffect(() => {
        let actif = true
        async function charger() {
            try {
                const f = await api('/api/familles/ma-famille') // MS3 lit mon identité dans le jeton
                const liste = await api(`/api/familles/${f.id}/placements`)
                // Le nom de chaque animal vient de MS1.
                const complets = await Promise.all((liste ?? []).map(async (p) => {
                    const animal = await api(`/api/animaux/${p.animalId}`).catch(() => null)
                    return { ...p, nomAnimal: animal?.nom ?? `Animal n°${p.animalId}` }
                }))
                if (!actif) return
                setFamille(f)
                setPlacements(complets.sort((a, b) => b.id - a.id))
            } catch (e) {
                if (actif) setErreur(e)
            } finally {
                if (actif) setChargement(false)
            }
        }
        charger()
        return () => { actif = false }
    }, [])

    return (
        <section className="page">
            <h1>Ma famille d'accueil</h1>

            {chargement && <p className="chargement" role="status">Chargement…</p>}

            {erreur && (erreur.status === 404
                ? <Message>Votre compte n'est pas encore enregistré comme famille d'accueil. Contactez le refuge.</Message>
                : <Message type="erreur">{erreur.message}</Message>)}

            {famille && (
                <>
                    <h2>{famille.nom}</h2>
                    <p className="note">{[famille.email, famille.telephone, famille.adresse].filter(Boolean).join(' · ')}</p>
                    <p>
                        <span className={`statut ${famille.statut}`}>{famille.statut === 'ACTIVE' ? 'Active' : 'Inactive'}</span>
                        {' '}<strong>{famille.placesLibres}</strong> place(s) libre(s) sur {famille.capacite}
                    </p>
                    <p>Espèces acceptées : {(famille.especesAcceptees ?? []).map((e) => ESPECES[e] ?? e).join(', ') || 'aucune'}</p>

                    <h2>Mes animaux accueillis</h2>
                    {placements.length === 0 && <p className="note">Aucun placement pour le moment.</p>}
                    <ul className="familles">
                        {placements.map((p) => (
                            <li key={p.id} className="placement">
                                <div>
                                    <strong>{p.nomAnimal}</strong>
                                    <p className="note">
                                        Depuis le {date(p.dateDebut)}
                                        {p.dateFinReelle ? `, jusqu'au ${date(p.dateFinReelle)}` : p.dateFinPrevue && `, fin prévue le ${date(p.dateFinPrevue)}`}
                                    </p>
                                </div>
                                <span className="statut">{STATUTS[p.statut]}</span>
                            </li>
                        ))}
                    </ul>
                </>
            )}
        </section>
    )
}