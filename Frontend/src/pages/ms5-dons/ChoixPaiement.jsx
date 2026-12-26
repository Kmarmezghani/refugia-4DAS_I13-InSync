// Petit formulaire de paiement : choisir le moyen de paiement puis payer.
// Le paiement est simulé : aucune carte n'est demandée, MS5 enregistre le paiement et crée le reçu.
import { useState } from 'react'
import { MODES_PAIEMENT, montant } from './outils.js'

export default function ChoixPaiement({ montantAPayer, onPayer, onAnnuler }) {
    const [mode, setMode] = useState('CARTE')
    const [envoi, setEnvoi] = useState(false)
    const [erreur, setErreur] = useState('')

    async function payer(e) {
        e.preventDefault()
        setEnvoi(true)
        setErreur('')
        try {
            await onPayer(mode)
        } catch (err) {
            setErreur(err.message)
            setEnvoi(false)
        }
    }

    return (
        <form className="paiement" onSubmit={payer}>
            <fieldset>
                <legend>Moyen de paiement</legend>
                <div className="paiement-choix">
                    {Object.entries(MODES_PAIEMENT).map(([valeur, texte]) => (
                        <label key={valeur}>
                            <input type="radio" name="mode" value={valeur} checked={mode === valeur} onChange={() => setMode(valeur)} />
                            {texte}
                        </label>
                    ))}
                </div>
            </fieldset>
            <p className="note">Paiement simulé pour la démonstration : aucune donnée bancaire n'est demandée.</p>
            <div className="actions">
                <button className="bouton" disabled={envoi}>{envoi ? 'Paiement…' : `Payer ${montant(montantAPayer)}`}</button>
                {onAnnuler && <button type="button" className="bouton discret" onClick={onAnnuler} disabled={envoi}>Plus tard</button>}
            </div>
            {erreur && <p className="erreur-courte" role="alert">{erreur}</p>}
        </form>
    )
}
