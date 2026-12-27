// « À suivre » : placements en retard ou qui finissent sous 7 jours.
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import { aujourdhui, date, useAnimaux } from './commun.jsx'

export default function Alertes({ ouvrir, apresChangement }) {
    const [liste, setListe] = useState([])
    const [confirme, setConfirme] = useState(null)
    const [erreur, setErreur] = useState('')
    const animaux = useAnimaux(liste)

    useEffect(() => {
        api('/api/placements?statut=EN_COURS&size=100')
            .then((r) => setListe((r?.content ?? [])
                .filter((p) => p.dateFinPrevue && p.dateFinPrevue <= aujourdhui(7))
                .sort((a, b) => a.dateFinPrevue.localeCompare(b.dateFinPrevue))))
            .catch((e) => setErreur(e.message))
    }, [])

    async function retour(p) {
        if (confirme !== p.id) return setConfirme(p.id)
        try {
            await api(`/api/placements/${p.id}/terminer?issue=RETOUR_AU_REFUGE`, { methode: 'PATCH' })
            apresChangement()
        } catch (e) { setErreur(e.message) }
    }

    if (!liste.length && !erreur) return null
    return (
        <div className="ms3-alertes">
            <h2>Alertes et fins proches</h2>
            {erreur && <p className="erreur-courte">{erreur}</p>}
            <ul>
                {liste.map((p) => (
                    <li key={p.id} className={p.dateFinPrevue < aujourdhui() ? 'ms3-RETARD' : 'ms3-BIENTOT'}>
                        <span><strong>{animaux[p.animalId]?.nom ?? `Animal n°${p.animalId}`}</strong> chez {p.famille?.nom}</span>
                        <span className="ms3-badge">{p.dateFinPrevue < aujourdhui() ? 'En retard depuis le' : 'Fin le'} {date(p.dateFinPrevue)}</span>
                        <button className="bouton discret" onClick={() => ouvrir(p.famille.id)}>Voir la famille</button>
                        <button className="bouton discret" onClick={() => retour(p)}>{confirme === p.id ? 'Confirmer' : 'Retour au refuge'}</button>
                    </li>
                ))}
            </ul>
        </div>
    )
}
