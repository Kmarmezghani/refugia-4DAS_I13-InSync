// Espace de la famille d'accueil connectée (lecture seule).
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { CartePlacement, useAnimaux, especeTexte, jours, aujourdhui } from './commun.jsx'
import './familles.css'

export default function MaFamille() {
    const [famille, setFamille] = useState(null)
    const [placements, setPlacements] = useState([])
    const [erreur, setErreur] = useState(null)
    const animaux = useAnimaux(placements)

    useEffect(() => {
        api('/api/familles/ma-famille')
            .then(async (f) => {
                setPlacements(await api(`/api/familles/${f.id}/placements`) ?? [])
                setFamille(f)
            })
            .catch(setErreur)
    }, [])

    const accueils = placements.filter((p) => p.statut !== 'ANNULE')
    const actifs = accueils.filter((p) => p.statut === 'EN_COURS')
    const anciens = placements.filter((p) => p.statut !== 'EN_COURS').sort((a, b) => b.id - a.id)
    const impact = [
        [new Set(accueils.map((p) => p.animalId)).size, 'animaux accueillis'],
        [accueils.filter((p) => p.issue === 'ADOPTION').length, 'adoptions rendues possibles'],
        [accueils.reduce((s, p) => s + Math.max(jours(p.dateDebut, p.dateFinReelle ?? aujourdhui()), 0), 0), 'jours de soins offerts'],
    ]
    const cartes = (liste) => <ul className="ms3-grille">{liste.map((p) => <CartePlacement key={p.id} p={p} animal={animaux[p.animalId]} />)}</ul>

    return (
        <section className="page">
            <h1>Ma famille d’accueil</h1>
            {!famille && !erreur && <p className="chargement" role="status">Chargement…</p>}
            {erreur && (erreur.status === 404
                ? <Message>Votre compte n’est pas encore enregistré comme famille d’accueil. Contactez le refuge.</Message>
                : <Message type="erreur">{erreur.message}</Message>)}
            {famille && <>
                <div className="ms3-profil">
                    <h2>{famille.nom}</h2>
                    <p>{[famille.email, famille.telephone, famille.adresse].filter(Boolean).join(' · ')}</p>
                    <p>{famille.especesAcceptees?.map((e) => <span key={e} className="ms3-puce">{especeTexte(e)}</span>)}</p>
                    <progress max={famille.capacite} value={famille.placesUtilisees} aria-label="Places occupées" />
                    <p>{famille.placesLibres} place(s) libre(s) sur {famille.capacite} · {famille.statut === 'ACTIVE' ? 'Famille active' : 'Famille inactive'}</p>
                </div>
                <div className="ms3-grille">
                    {impact.map(([n, texte]) => <div key={texte} className="ms3-tuile"><strong>{n}</strong><span>{texte}</span></div>)}
                </div>
                <h2>À la maison en ce moment</h2>
                {actifs.length ? cartes(actifs) : <p className="note">Aucun protégé à la maison pour le moment.</p>}
                <h2>Anciens protégés</h2>
                {anciens.length ? cartes(anciens) : <p className="note">Votre histoire commence bientôt.</p>}
            </>}
        </section>
    )
}
