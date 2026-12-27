// Faire un don au refuge ou pour un animal, puis le payer.
import { useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import ChoixPaiement from './ChoixPaiement.jsx'
import BoutonRecu from './Recu.jsx'
import { montant } from './outils.js'

export default function FormulaireDon({ donateurId, animaux, nomAnimal, apresChangement }) {
    const [cible, setCible] = useState('refuge')
    const [animalId, setAnimalId] = useState('')
    const [somme, setSomme] = useState('')
    const [mot, setMot] = useState('')
    const [envoi, setEnvoi] = useState(false)
    const [erreur, setErreur] = useState('')
    const [don, setDon] = useState(null)
    const [paiement, setPaiement] = useState(null)

    function recommencer() {
        setCible('refuge')
        setAnimalId('')
        setSomme('')
        setMot('')
        setErreur('')
        setDon(null)
        setPaiement(null)
    }

    async function envoyer(e) {
        e.preventDefault()
        setErreur('')
        if (!(Number(somme) > 0)) return setErreur('Indiquez un montant supérieur à 0.')
        if (cible === 'animal' && !animalId) return setErreur('Choisissez un animal.')

        setEnvoi(true)
        try {
            const cree = await api('/api/dons', {
                methode: 'POST',
                corps: {
                    donateurId,
                    animalId: cible === 'animal' ? Number(animalId) : null,
                    montant: Number(somme),
                    message: mot.trim() || null,
                },
            })
            setDon(cree)
            apresChangement()
        } catch (err) {
            setErreur(err.message)
        } finally {
            setEnvoi(false)
        }
    }

    async function payer(mode) {
        const resultat = await api(`/api/dons/${don.id}/paiements`, { methode: 'POST', corps: { modePaiement: mode } })
        setPaiement(resultat)
        apresChangement()
    }

    if (paiement) {
        return (
            <div className="carte-don">
                <div className="don-entete"><h2>Faire un don</h2></div>
                <Message type="succes">
                    Merci ! Votre don de {montant(paiement.montant)} pour {don.animalId == null ? 'le refuge' : nomAnimal(don.animalId)} est payé.
                    Reçu n° <strong>{paiement.numeroRecu}</strong>.
                </Message>
                <div className="actions">
                    <BoutonRecu
                        numero={paiement.numeroRecu}
                        somme={paiement.montant}
                        date={paiement.datePaiement}
                        objet={don.animalId == null ? 'Don au refuge' : `Don pour ${nomAnimal(don.animalId)}`}
                        mode={paiement.modePaiement}
                    />
                    <button className="bouton discret" onClick={recommencer}>Faire un autre don</button>
                </div>
            </div>
        )
    }

    if (don) {
        return (
            <div className="carte-don">
                <div className="don-entete"><h2>Faire un don</h2></div>
                <Message>Votre don de {montant(don.montant)} est enregistré. Il reste à le payer.</Message>
                <ChoixPaiement montantAPayer={don.montant} onPayer={payer} onAnnuler={recommencer} />
            </div>
        )
    }

    return (
        <form className="formulaire carte-don" onSubmit={envoyer}>
            <div className="don-entete">
                <h2>Faire un don</h2>
                <div className="don-cible" role="radiogroup" aria-label="Destination du don">
                    <label><input type="radio" name="cible" checked={cible === 'refuge'} onChange={() => setCible('refuge')} /> Pour tout le refuge</label>
                    <label><input type="radio" name="cible" checked={cible === 'animal'} onChange={() => setCible('animal')} /> Pour un animal</label>
                </div>
            </div>
            <div className="don-champs">
                {cible === 'animal' && (
                    <label className="champ">
                        Animal
                        <select value={animalId} onChange={(e) => setAnimalId(e.target.value)}>
                            <option value="">Choisir un animal</option>
                            {animaux.map((a) => <option key={a.id} value={a.id}>{a.nom}</option>)}
                        </select>
                    </label>
                )}
                <label className="champ">
                    Montant (DT)
                    <input type="number" min="1" step="0.01" inputMode="decimal" value={somme} onChange={(e) => setSomme(e.target.value)} />
                </label>
                <label className="champ">
                    Message (facultatif)
                    <textarea rows="2" maxLength="500" value={mot} onChange={(e) => setMot(e.target.value)} />
                </label>
            </div>
            {erreur && <Message type="erreur">{erreur}</Message>}
            <button className="bouton" disabled={envoi}>{envoi ? 'Envoi…' : 'Continuer vers le paiement'}</button>
        </form>
    )
}