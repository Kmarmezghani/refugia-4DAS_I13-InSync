// Assistant : on choisit un animal, les meilleures familles sont proposées.
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { aujourdhui, especeTexte } from './commun.jsx'

export default function Assistant({ enregistre }) {
    const [animaux, setAnimaux] = useState([])
    const [animal, setAnimal] = useState(null)
    const [familles, setFamilles] = useState(null)
    const [debut, setDebut] = useState(aujourdhui())
    const [fin, setFin] = useState(aujourdhui(30))
    const [notes, setNotes] = useState('')
    const [erreur, setErreur] = useState('')
    const [envoi, setEnvoi] = useState(false)

    useEffect(() => {
        api('/api/animaux?statut=DISPONIBLE&size=100')
            .then((r) => setAnimaux(r?.content ?? []))
            .catch((e) => setErreur(e.message))
    }, [])

    async function choisir(id) {
        const a = animaux.find((x) => String(x.id) === id)
        setAnimal(a); setFamilles(null); setErreur('')
        if (!a) return
        try {
            const r = await api(`/api/familles?disponibles=true&espece=${a.espece}&size=100`)
            setFamilles([...(r?.content ?? [])].sort((x, y) => y.placesLibres - x.placesLibres))
        } catch (e) { setErreur(e.message) }
    }

    async function placer(f) {
        if (!debut || !fin) return setErreur('Indiquez la date de début et la date de fin prévue.')
        if (fin < debut) return setErreur('La date de fin prévue doit être après la date de début.')
        setErreur('')
        setEnvoi(true)
        try {
            await api('/api/placements', {
                methode: 'POST',
                corps: {
                    animalId: animal.id,
                    familleId: f.id,
                    dateDebut: debut,
                    dateFinPrevue: fin,
                    notes: notes.trim(),
                },
            })
            enregistre()
        } catch (e) {
            setErreur(e.message)
            setEnvoi(false)
        }
    }

    return (
        <form className="formulaire" noValidate onSubmit={(e) => e.preventDefault()}>
            <label className="champ">Animal disponible
                <select value={animal?.id ?? ''} onChange={(e) => choisir(e.target.value)}>
                    <option value="">Choisir…</option>
                    {animaux.map((a) => <option key={a.id} value={a.id}>{a.nom} ({especeTexte(a.espece)})</option>)}
                </select>
            </label>
            <label className="champ">Date de début
                <input type="date" value={debut} onChange={(e) => setDebut(e.target.value)} />
            </label>
            <label className="champ">Fin prévue
                <input type="date" min={debut} value={fin} onChange={(e) => setFin(e.target.value)} />
            </label>
            <label className="champ">Notes (optionnel)
                <textarea rows="2" value={notes} onChange={(e) => setNotes(e.target.value)} />
            </label>
            {erreur && <Message type="erreur">{erreur}</Message>}
            {familles?.length === 0 && <Message>Aucune famille disponible pour cette espèce.</Message>}
            <ul className="ms3-pile">
                {familles?.map((f, i) => (
                    <li key={f.id} className="ms3-carte">
                        <span className="ms3-badge">{i === 0 ? '⭐ Meilleur choix' : 'Compatible'}</span>
                        <h3>{f.nom}</h3>
                        <p className="note">{f.placesLibres} place(s) libre(s) · accepte {especeTexte(animal.espece)}</p>
                        <button type="button" className="bouton" disabled={envoi} onClick={() => placer(f)}>
                            {envoi ? 'Enregistrement…' : 'Placer ici'}
                        </button>
                    </li>
                ))}
            </ul>
        </form>
    )
}