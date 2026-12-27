// Tableau de bord des familles d'accueil.
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import { ESPECES } from '../ms1-animaux/constantes.js'

export default function Statistiques() {
    const [s, setS] = useState(null)
    useEffect(() => { api('/api/familles/statistiques').then(setS).catch(() => setS(null)) }, [])
    if (!s) return null

    const taux = s.placesTotales ? Math.round((s.placesOccupees * 100) / s.placesTotales) : 0
    const max = Math.max(1, ...Object.values(s.placesLibresParEspece))

    return (
        <div className="ms3-stats">
            <div className="ms3-tuile">
                <div className="ms3-anneau" style={{ '--taux': `${taux}%` }}><strong>{taux}%</strong></div>
                <span>Occupation : {s.placesOccupees} / {s.placesTotales} places</span>
            </div>
            <div className="ms3-tuile"><strong>{s.tauxAdoption}%</strong><span>des accueils finis par une adoption</span></div>
            <div className="ms3-tuile"><strong>{s.dureeMoyenne}</strong><span>jours d'accueil en moyenne</span></div>
            <div className={`ms3-tuile ${s.enRetard ? 'alerte' : ''}`}><strong>{s.enRetard}</strong><span>placement(s) en retard</span></div>
            <div className="ms3-tuile large">
                <span>Places libres par espèce</span>
                {Object.entries(s.placesLibresParEspece).map(([espece, n]) => (
                    <div key={espece} className="ms3-barre">
                        <span>{ESPECES[espece] ?? espece}</span>
                        <div><i style={{ width: `${(n / max) * 100}%` }} /></div>
                        <b>{n}</b>
                    </div>
                ))}
            </div>
        </div>
    )
}
