// Page du personnel : total collecté sur une période et animaux les plus soutenus (GET /api/stats/dons).
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { dateEnFrancais, dateIso, montant, useAnimaux } from './outils.js'
import './dons.css'

function premierDuMois() {
    const aujourdHui = new Date()
    return dateIso(new Date(aujourdHui.getFullYear(), aujourdHui.getMonth(), 1))
}

export default function StatistiquesDons() {
    const { nomAnimal } = useAnimaux()
    const [debut, setDebut] = useState(premierDuMois())
    const [fin, setFin] = useState(dateIso(new Date()))
    const [stats, setStats] = useState(null)
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')

    useEffect(() => {
        let actif = true
        if (!debut || !fin) return
        if (debut > fin) {
            setErreur('La date de début doit être avant la date de fin.')
            setChargement(false)
            return
        }
        setChargement(true)
        setErreur('')
        api(`/api/stats/dons?debut=${debut}&fin=${fin}`)
            .then((resultat) => actif && setStats(resultat))
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))
        return () => { actif = false }
    }, [debut, fin])

    const animaux = stats?.animauxLesPlusSoutenus ?? []
    const plusGrand = Math.max(1, ...animaux.map((a) => Number(a.montantTotal)))

    return (
        <section className="page">
            <div className="titre-rang">
                <h1>Statistiques des dons</h1>
                <label className="filtre">
                    Du
                    <input type="date" value={debut} max={fin} onChange={(e) => setDebut(e.target.value)} />
                </label>
                <label className="filtre">
                    Au
                    <input type="date" value={fin} min={debut} onChange={(e) => setFin(e.target.value)} />
                </label>
            </div>

            {chargement && <p className="chargement" role="status">Calcul des statistiques…</p>}

            {!chargement && erreur && <Message type="erreur">{erreur}</Message>}

            {!chargement && !erreur && stats && (
                <>
                    <p className="note">Du {dateEnFrancais(stats.debut)} au {dateEnFrancais(stats.fin)}</p>
                    <ul className="chiffres">
                        <li><strong>{montant(stats.totalCollecte)}</strong><span>collectés</span></li>
                        <li><strong>{stats.nombreDons}</strong><span>dons payés</span></li>
                        <li><strong>{stats.nombrePaiementsParrainage}</strong><span>mois de parrainage payés</span></li>
                    </ul>

                    <h2 className="bloc">Animaux les plus soutenus</h2>
                    {animaux.length === 0
                        ? <Message>Aucun don pour un animal sur cette période.</Message>
                        : (
                            <ol className="classement">
                                {animaux.map((a) => (
                                    <li key={a.animalId}>
                                        <span className="classement-nom">{nomAnimal(a.animalId)}</span>
                                        <span className="classement-barre" aria-hidden="true">
                                            <span style={{ width: `${(Number(a.montantTotal) / plusGrand) * 100}%` }} />
                                        </span>
                                        <span className="classement-montant">{montant(a.montantTotal)}</span>
                                    </li>
                                ))}
                            </ol>
                        )}
                </>
            )}
        </section>
    )
}
