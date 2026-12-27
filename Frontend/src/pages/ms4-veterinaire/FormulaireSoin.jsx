import { useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'

function aujourdHui() {
    const d = new Date()
    return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

export default function FormulaireSoin({ edition, dossierId, notes, annuler, enregistrer }) {
    const { type, element } = edition
    const [debut, setDebut] = useState(element?.dateVaccination ?? aujourdHui())
    const [attente, setAttente] = useState(false)
    const [erreur, setErreur] = useState('')

    async function soumettre(e) {
        e.preventDefault()
        const donnees = new FormData(e.currentTarget)
        const texte = cle => donnees.get(cle)?.trim() || null
        const nombre = cle => texte(cle) === null ? null : Number(texte(cle))
        let chemin = type
        let corps
        switch (type) {
            case 'notes':
                chemin = 'records/' + dossierId
                corps = { notesGenerales: texte('notesGenerales') }
                break
            case 'consultations':
                corps = {
                    dossierId, dateConsultation: texte('dateConsultation'), motif: texte('motif'),
                    diagnostic: texte('diagnostic'), poids: nombre('poids'), temperature: nombre('temperature'),
                    remarques: texte('remarques'),
                }
                break
            case 'vaccinations':
                corps = { vaccin: texte('vaccin'), dateVaccination: debut, dateRappel: texte('dateRappel') }
                if (element) chemin += '/' + element.id
                else corps.dossierId = dossierId
                break
            case 'treatments':
                corps = { dossierId, medicament: texte('medicament'), posologie: texte('posologie'),
                    dateDebut: debut, dateFin: texte('dateFin') }
                break
            case 'statut':
                chemin = 'treatments/' + element.id + '/status'
                corps = { statut: texte('statut') }
                break
        }
        const methode = element || type === 'notes' ? 'PATCH' : 'POST'
        setAttente(true)
        setErreur('')
        try {
            const resultat = await api('/api/vet/' + chemin, { methode, corps })
            enregistrer(resultat)
        } catch (e) {
            setErreur(e.message)
            setAttente(false)
        }
    }

    return (
        <form className="formulaire vet-form" onSubmit={soumettre}>
            <fieldset disabled={attente}>
                {type === 'notes' && (
                    <label className="champ">Notes du dossier
                        <textarea name="notesGenerales" rows="4" defaultValue={notes ?? ''} />
                    </label>
                )}
                {type === 'consultations' && <>
                    <legend>Nouvelle consultation</legend>
                    <div className="deux-colonnes">
                        <label className="champ">Date de consultation<input type="date" name="dateConsultation" defaultValue={debut} required /></label>
                        <label className="champ">Motif<input name="motif" required pattern=".*\S.*" /></label>
                    </div>
                    <label className="champ">Diagnostic (facultatif)<textarea name="diagnostic" rows="2" /></label>
                    <div className="deux-colonnes">
                        <label className="champ">Poids en kg (facultatif)<input type="number" step="any" min="0.001" name="poids" /></label>
                        <label className="champ">Température en °C (facultatif)<input type="number" step="any" name="temperature" /></label>
                    </div>
                    <label className="champ">Remarques (facultatif)<textarea name="remarques" rows="2" /></label>
                </>}
                {type === 'vaccinations' && <>
                    <legend>{element ? 'Corriger la vaccination' : 'Nouvelle vaccination'}</legend>
                    <label className="champ">Vaccin<input name="vaccin" defaultValue={element?.vaccin} required pattern=".*\S.*" /></label>
                    <div className="deux-colonnes">
                        <label className="champ">Date de vaccination<input type="date" required value={debut} onChange={e => setDebut(e.target.value)} /></label>
                        <label className="champ">Rappel (facultatif)<input type="date" name="dateRappel" min={debut} defaultValue={element?.dateRappel ?? ''} /></label>
                    </div>
                </>}
                {type === 'treatments' && <>
                    <legend>Nouveau traitement</legend>
                    <label className="champ">Médicament<input name="medicament" required pattern=".*\S.*" /></label>
                    <label className="champ">Posologie<textarea name="posologie" rows="2" required /></label>
                    <div className="deux-colonnes">
                        <label className="champ">Début<input type="date" required value={debut} onChange={e => setDebut(e.target.value)} /></label>
                        <label className="champ">Fin (facultative)<input type="date" name="dateFin" min={debut} /></label>
                    </div>
                </>}
                {type === 'statut' && <>
                    <legend>{element.medicament}</legend>
                    <label className="champ">Nouveau statut
                        <select name="statut" required defaultValue="">
                            <option value="" disabled>Choisir une action</option>
                            {element.statut === 'SUSPENDU' ? <option value="EN_COURS">Reprendre</option> : <option value="SUSPENDU">Suspendre</option>}
                            <option value="TERMINE">Terminer définitivement</option>
                        </select>
                    </label>
                    <p>Un traitement terminé ne pourra plus être repris.</p>
                </>}
                {erreur && <Message type="erreur">{erreur}</Message>}
                <div className="actions">
                    <button className="bouton" type="submit">{attente ? 'Enregistrement…' : 'Enregistrer'}</button>
                    <button className="bouton discret" type="button" onClick={annuler}>Annuler</button>
                </div>
            </fieldset>
        </form>
    )
}
