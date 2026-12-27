// Placements d'une famille (dans le panneau latéral).
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { CartePlacement, useAnimaux } from './commun.jsx'

export default function Placements({ famille, apresChangement }) {
    const [placements, setPlacements] = useState([])
    const [onglet, setOnglet] = useState('cours')
    const [confirme, setConfirme] = useState('')
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)
    const animaux = useAnimaux(placements)

    useEffect(() => {
        api(`/api/familles/${famille.id}/placements`)
            .then((l) => setPlacements([...(l ?? [])].sort((a, b) => b.id - a.id)))
            .catch((e) => setErreur(e.message))
    }, [famille.id, essai])

    async function agir(cle, adresse) {
        if (confirme !== cle) return setConfirme(cle) // premier clic : demander confirmation
        try {
            await api(adresse, { methode: 'PATCH' })
            setEssai((n) => n + 1)
            apresChangement()
        } catch (e) { setErreur(e.message) }
        setConfirme('')
    }

    const enCours = placements.filter((p) => p.statut === 'EN_COURS')
    const passes = placements.filter((p) => p.statut !== 'EN_COURS')
    const liste = onglet === 'cours' ? enCours : passes

    return <>
        <div className="ms3-onglets">
            <button className={onglet === 'cours' ? 'actif' : ''} onClick={() => setOnglet('cours')}>En cours ({enCours.length})</button>
            <button className={onglet === 'passes' ? 'actif' : ''} onClick={() => setOnglet('passes')}>Historique ({passes.length})</button>
        </div>
        {erreur && <Message type="erreur">{erreur}</Message>}
        {liste.length === 0 && <p className="note">Rien à afficher.</p>}
        <ul className="ms3-pile">
            {liste.map((p) => (
                <CartePlacement key={p.id} p={p} animal={animaux[p.animalId]}>
                    {p.statut === 'EN_COURS' && (
                        <div className="actions">
                            <button className="bouton discret" onClick={() => agir(`t${p.id}`, `/api/placements/${p.id}/terminer?issue=RETOUR_AU_REFUGE`)}>
                                {confirme === `t${p.id}` ? 'Confirmer le retour' : 'Retour au refuge'}
                            </button>
                            <button className="bouton discret" onClick={() => agir(`a${p.id}`, `/api/placements/${p.id}/annuler`)}>
                                {confirme === `a${p.id}` ? 'Confirmer l’annulation' : 'Annuler (erreur)'}
                            </button>
                        </div>
                    )}
                </CartePlacement>
            ))}
        </ul>
    </>
}
