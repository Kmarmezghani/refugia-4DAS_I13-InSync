import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'

export function dateFr(iso) {
    return new Date(iso + 'T12:00:00').toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' })
}

export function EtatVaccin({ statut }) {
    const libelles = { EN_RETARD: 'En retard', A_RAPPELER: 'À rappeler', A_JOUR: 'À jour' }
    return <span className={'vet-etat ' + statut}>{libelles[statut] ?? statut}</span>
}

// Une réponse tardive ne doit jamais s'afficher sur le dossier d'un autre animal.
export function useLecture(url, accepterAbsence = false) {
    const [resultat, setResultat] = useState(null)
    const [essai, setEssai] = useState(0)
    useEffect(() => {
        if (!url) return
        let actif = true
        api(url).then(data => {
            if (actif) setResultat({ url, essai, data })
        }).catch(e => {
            if (!actif) return
            if (accepterAbsence && e.status === 404) setResultat({ url, essai, data: null })
            else setResultat({ url, essai, erreur: e.message })
        })
        return () => { actif = false }
    }, [url, essai, accepterAbsence])

    const courant = resultat?.url === url && resultat.essai === essai
    return {
        ...(courant ? resultat : { chargement: Boolean(url) }),
        recharger: () => setEssai(n => n + 1),
    }
}

export function Attente({ lecture }) {
    if (lecture.chargement) return <p className="chargement" role="status">Chargement…</p>
    if (!lecture.erreur) return null
    return <Message type="erreur" action={<button className="bouton discret" onClick={lecture.recharger}>Réessayer</button>}>
        {lecture.erreur}
    </Message>
}
