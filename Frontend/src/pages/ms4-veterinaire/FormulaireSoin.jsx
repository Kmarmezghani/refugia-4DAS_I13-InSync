import { useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'

function aujourdHui() {
    const d = new Date()
    return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

export default function FormulaireSoin({ edition, dossierId, notes, annuler, enregistrer }) {
    const { type, element, rubrique } = edition
    const jour = aujourdHui()
    const [debut, setDebut] = useState(element?.dateVaccination ?? element?.dateDebut ?? jour)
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
                    dateConsultation: texte('dateConsultation'), motif: texte('motif'),
                    diagnostic: texte('diagnostic'), poids: nombre('poids'), temperature: nombre('temperature'),
                    remarques: texte('remarques'),
                }
                if (element) chemin += '/' + element.id
                else corps.dossierId = dossierId
                break
            case 'vaccinations':
                corps = { vaccin: texte('vaccin'), dateVaccination: debut, dateRappel: texte('dateRappel') }
                if (element) chemin += '/' + element.id
                else corps.dossierId = dossierId
                break
            case 'treatments':
                corps = { medicament: texte('medicament'), posologie: texte('posologie'),
                    dateDebut: debut, dateFin: texte('dateFin') }
                if (element) chemin += '/' + element.id
                else corps.dossierId = dossierId
                break
            case 'statut':
                chemin = 'treatments/' + element.id + '/status'
                corps = { statut: texte('statut') }
                break
            case 'annulation':
                chemin = rubrique + '/' + element.id + '/annulation'
                corps = { motif: texte('motif') }
                break
        }
        const champObligatoire = { consultations: 'motif', vaccinations: 'vaccin', treatments: 'posologie', annulation: 'motif' }[type]
        if ((champObligatoire && !corps[champObligatoire]) || (type === 'treatments' && !corps.medicament)) {
            setErreur('Renseignez les champs obligatoires.')
            return
        }
        if (type === 'consultations' && [corps.poids, corps.temperature]
            .some(valeur => valeur !== null && (!Number.isFinite(valeur) || valeur <= 0))) {
            setErreur('Le poids et la température doivent être strictement positifs.')
            return
        }
        let methode = 'POST'
        if (element && (type === 'consultations' || type === 'treatments')) methode = 'PUT'
        if (type === 'notes' || type === 'statut' || (type === 'vaccinations' && element)) methode = 'PATCH'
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
                    <legend>{element ? 'Modifier la consultation' : 'Nouvelle consultation'}</legend>
                    <div className="deux-colonnes">
                        <label className="champ">Date de consultation<input type="date" name="dateConsultation" defaultValue={element?.dateConsultation ?? jour} max={jour} required /></label>
                        <label className="champ">Motif<input name="motif" defaultValue={element?.motif} required maxLength={2000} /></label>
                    </div>
                    <label className="champ">Diagnostic (facultatif)<textarea name="diagnostic" rows="2" defaultValue={element?.diagnostic ?? ''} maxLength={2000} /></label>
                    <div className="deux-colonnes">
                        <label className="champ">Poids en kg (facultatif)<input type="number" step="any" min="0" max="1000000" name="poids" defaultValue={element?.poids} /></label>
                        <label className="champ">Température en °C (facultatif)<input type="number" step="any" min="0" max="100" name="temperature" defaultValue={element?.temperature} /></label>
                    </div>
                    <label className="champ">Remarques (facultatif)<textarea name="remarques" rows="2" defaultValue={element?.remarques ?? ''} maxLength={2000} /></label>
                </>}
                {type === 'vaccinations' && <>
                    <legend>{element ? 'Corriger la vaccination' : 'Nouvelle vaccination'}</legend>
                    <label className="champ">Vaccin<input name="vaccin" defaultValue={element?.vaccin} required maxLength={2000} /></label>
                    <div className="deux-colonnes">
                        <label className="champ">Date de vaccination<input type="date" required max={jour} value={debut} onChange={e => setDebut(e.target.value)} /></label>
                        <label className="champ">Rappel (facultatif)<input type="date" name="dateRappel" min={debut} defaultValue={element?.dateRappel ?? ''} /></label>
                    </div>
                </>}
                {type === 'treatments' && <>
                    <legend>{element ? 'Modifier le traitement' : 'Nouveau traitement'}</legend>
                    <label className="champ">Médicament<input name="medicament" required defaultValue={element?.medicament} maxLength={2000} /></label>
                    <label className="champ">Posologie<textarea name="posologie" rows="2" required defaultValue={element?.posologie} maxLength={2000} /></label>
                    <div className="deux-colonnes">
                        <label className="champ">Début<input type="date" required value={debut} onChange={e => setDebut(e.target.value)} /></label>
                        <label className="champ">Fin (facultative)<input type="date" name="dateFin" min={debut} defaultValue={element?.dateFin ?? ''} /></label>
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
                {type === 'annulation' && <>
                    <legend>Annuler cette entrée</legend>
                    <p>{element.motif ?? element.vaccin ?? element.medicament} sera retiré du dossier actif.</p>
                    <label className="champ">Motif de l’annulation<textarea name="motif" rows="3" required maxLength={500} /></label>
                </>}
                {erreur && <Message type="erreur">{erreur}</Message>}
                <div className="actions">
                    <button className="bouton" type="submit">{attente ? 'Enregistrement…' : type === 'annulation' ? 'Confirmer l’annulation' : 'Enregistrer'}</button>
                    <button className="bouton discret" type="button" onClick={annuler}>{type === 'annulation' ? 'Retour' : 'Annuler'}</button>
                </div>
            </fieldset>
        </form>
    )
}
