// Statistiques du refuge (ADMIN) : GET /api/animaux/statistiques
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { ESPECES, STATUTS } from './constantes.js'
import './animaux.css'

function Barres({ titre, valeurs, libelles }) {
    const max = Math.max(1, ...Object.values(valeurs))
    return (
        <div className="bloc">
            <h2>{titre}</h2>
            <ul className="barres">
                {Object.entries(valeurs).map(([cle, nombre]) => (
                    <li key={cle}>
                        <span>{libelles[cle] ?? cle}</span>
                        <span className="barre"><span style={{ width: `${(nombre / max) * 100}%` }} /></span>
                        <strong>{nombre}</strong>
                    </li>
                ))}
            </ul>
        </div>
    )
}

export default function Statistiques() {
    const [stats, setStats] = useState(null)
    const [erreur, setErreur] = useState('')

    useEffect(() => {
        api('/api/animaux/statistiques').then(setStats).catch((e) => setErreur(e.message))
    }, [])

    if (erreur) return <section className="page"><Message type="erreur">{erreur}</Message></section>
    if (!stats) return <p className="page chargement" role="status">Chargement des statistiques…</p>

    return (
        <section className="page">
            <h1>Statistiques du refuge</h1>
            <div className="chiffres">
                <div><strong>{stats.total}</strong><span>animaux enregistrés</span></div>
                <div>
                    <strong>{stats.dureeMoyenneSejourJours ?? '–'}</strong>
                    <span>{stats.dureeMoyenneSejourJours == null ? 'aucune adoption pour le moment' : 'jours de séjour en moyenne avant adoption'}</span>
                </div>
            </div>
            <Barres titre="Par statut" valeurs={stats.parStatut} libelles={STATUTS} />
            <Barres titre="Par espèce" valeurs={stats.parEspece} libelles={ESPECES} />
        </section>
    )
}