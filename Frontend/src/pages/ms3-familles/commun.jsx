// Éléments partagés par les écrans MS3.
import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import Maison from '../../components/Maison.jsx'
import { ESPECES } from '../ms1-animaux/constantes.js'

export const aujourdhui = (plus = 0) => new Date(Date.now() + plus * 864e5).toLocaleDateString('en-CA')
export const jours = (a, b) => Math.round((new Date(b) - new Date(a)) / 864e5)
export const date = (d) => new Date(d).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' })
export const especeTexte = (e) => ESPECES[e] ?? e

// Panneau latéral : <dialog> gère déjà la touche Échap ; un clic sur le fond ferme aussi.
export function Tiroir({ titre, fermer, children }) {
    const ref = useRef(null)
    useEffect(() => { if (!ref.current.open) ref.current.showModal() }, [])
    return (
        <dialog ref={ref} className="ms3-tiroir" onClose={fermer} onClick={(e) => e.target === ref.current && fermer()}>
            <div>
                <header><h2>{titre}</h2><button type="button" className="bouton discret" onClick={fermer}>Fermer</button></header>
                {children}
            </div>
        </dialog>
    )
}

// Les fiches animaux (MS1) des placements donnés.
export function useAnimaux(placements) {
    const [animaux, setAnimaux] = useState({})
    const ids = [...new Set(placements.map((p) => p.animalId))].join(',')
    useEffect(() => {
        if (!ids) return
        Promise.all(ids.split(',').map((id) => api(`/api/animaux/${id}`).catch(() => null).then((a) => [id, a])))
            .then((paires) => setAnimaux(Object.fromEntries(paires)))
    }, [ids])
    return animaux
}

const FINS = {
    ADOPTION: ['🎉 Adopté', 'Cet animal a trouvé sa famille pour toujours. Merci !'],
    RETOUR_AU_REFUGE: ['Retour au refuge', 'L’accueil est terminé, l’animal est revenu au refuge.'],
    ANNULATION: ['Annulé', 'Ce placement a été annulé.'],
}

export function CartePlacement({ p, animal, children }) {
    const enCours = p.statut === 'EN_COURS'
    const reste = enCours && p.dateFinPrevue ? jours(aujourdhui(), p.dateFinPrevue) : null
    const type = !enCours ? p.issue ?? 'ANNULATION' : reste < 0 && reste !== null ? 'RETARD' : 'EN_COURS'
    const [badge, texte] = FINS[type] ?? [type === 'RETARD' ? 'En retard' : 'En cours', '']
    const total = p.dateFinPrevue ? Math.max(jours(p.dateDebut, p.dateFinPrevue), 1) : 0
    const photo = animal?.photoPrincipale ?? animal?.photos?.find((x) => x.principale)?.url ?? animal?.photos?.[0]?.url

    return (
        <li className={`ms3-carte ms3-${type}`}>
            <div className="ms3-ligne">
                <Maison nom={animal?.nom ?? '?'} photo={photo} />
                <div>
                    <h3><Link to={`/animaux/${p.animalId}`}>{animal?.nom ?? `Animal n°${p.animalId}`}</Link></h3>
                    <p className="note">{[animal && especeTexte(animal.espece), animal?.race].filter(Boolean).join(' · ')}</p>
                    <span className="ms3-badge">{badge}</span>
                </div>
            </div>
            <p className="note">{date(p.dateDebut)} → {p.dateFinReelle ? date(p.dateFinReelle) : p.dateFinPrevue ? date(p.dateFinPrevue) : '…'}</p>
            {reste !== null && <>
                <progress max={total} value={Math.min(Math.max(jours(p.dateDebut, aujourdhui()), 0), total)} aria-label="Durée écoulée" />
                <p>{reste < 0 ? `${-reste} jour(s) de retard` : `${reste} jour(s) restant(s)`}</p>
            </>}
            {texte && <p>{texte}</p>}
            {p.notes && <p className="note">Note : {p.notes}</p>}
            {children}
        </li>
    )
}
