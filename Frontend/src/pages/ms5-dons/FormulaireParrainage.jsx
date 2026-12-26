// Parrainer un animal : un soutien mensuel. Le premier mois se paie dans « Mes parrainages ».
import { useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { montant } from './outils.js'

export default function FormulaireParrainage({ donateurId, animaux, nomAnimal, apresChangement }) {
    const [animalId, setAnimalId] = useState('')
    const [somme, setSomme] = useState('')
    const [envoi, setEnvoi] = useState(false)
    const [erreur, setErreur] = useState('')
    const [succes, setSucces] = useState('')

    const parrainables = animaux.filter((a) => a.statut !== 'ADOPTE')

    async function envoyer(e) {
        e.preventDefault()
        setErreur('')
        setSucces('')
        if (!animalId) return setErreur('Choisissez un animal.')
        if (!(Number(somme) > 0)) return setErreur('Indiquez un montant mensuel supérieur à 0.')

        setEnvoi(true)
        try {
            const cree = await api('/api/parrainages', {
                methode: 'POST',
                corps: { donateurId, animalId: Number(animalId), montantMensuel: Number(somme) },
            })
            setSucces(`Vous parrainez ${nomAnimal(cree?.animalId ?? Number(animalId))} pour ${montant(cree?.montantMensuel ?? somme)} par mois. Payez le premier mois dans « Mes parrainages » ci-dessous.`)
            setAnimalId('')
            setSomme('')
            apresChangement()
        } catch (err) {
            setErreur(err.message)
        } finally {
            setEnvoi(false)
        }
    }

    return (
        <form className="formulaire carte-don" onSubmit={envoyer}>
            <div className="don-entete">
                <h2>Parrainer un animal</h2>
            </div>
            <div className="don-champs">
                <p className="note">Un soutien chaque mois pour un animal précis, jusqu'à son adoption.</p>
                <label className="champ">
                    Animal
                    <select value={animalId} onChange={(e) => setAnimalId(e.target.value)}>
                        <option value="">Choisir un animal</option>
                        {parrainables.map((a) => <option key={a.id} value={a.id}>{a.nom}</option>)}
                    </select>
                </label>
                <label className="champ">
                    Montant par mois (DT)
                    <input type="number" min="1" step="0.01" inputMode="decimal" value={somme} onChange={(e) => setSomme(e.target.value)} />
                </label>
            </div>
            {erreur && <Message type="erreur">{erreur}</Message>}
            {succes && <Message type="succes">{succes}</Message>}
            <button className="bouton" disabled={envoi}>{envoi ? 'Envoi…' : 'Parrainer'}</button>
        </form>
    )
}