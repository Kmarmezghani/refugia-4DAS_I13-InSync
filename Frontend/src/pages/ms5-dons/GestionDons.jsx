// Page du personnel : tous les dons, filtres et annulation d'un don en attente (MS5).
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { STATUTS_DON, dateEnFrancais, montant, useAnimaux } from './outils.js'
import './dons.css'

export default function GestionDons() {
    const { animaux, nomAnimal } = useAnimaux()
    const [dons, setDons] = useState([])
    const [animalId, setAnimalId] = useState('')
    const [statut, setStatut] = useState('')
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)

    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')
        api(`/api/dons${animalId ? `?animalId=${animalId}` : ''}`)
            .then((resultat) => actif && setDons(resultat ?? []))
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))
        return () => { actif = false }
    }, [animalId, essai])

    const affiches = statut ? dons.filter((d) => d.statut === statut) : dons
    const total = affiches.filter((d) => d.statut === 'VALIDE').reduce((somme, d) => somme + Number(d.montant), 0)

    return (
        <section className="page">
            <div className="titre-rang">
                <h1>Dons reçus</h1>
                <label className="filtre">
                    Animal
                    <select value={animalId} onChange={(e) => setAnimalId(e.target.value)}>
                        <option value="">Tous</option>
                        {animaux.map((a) => <option key={a.id} value={a.id}>{a.nom}</option>)}
                    </select>
                </label>
                <label className="filtre">
                    Statut
                    <select value={statut} onChange={(e) => setStatut(e.target.value)}>
                        <option value="">Tous</option>
                        {Object.entries(STATUTS_DON).map(([valeur, texte]) => <option key={valeur} value={valeur}>{texte}</option>)}
                    </select>
                </label>
            </div>

            {chargement && <p className="chargement" role="status">Chargement des dons…</p>}

            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>
                    {erreur}
                </Message>
            )}

            {!chargement && !erreur && affiches.length === 0 && <Message>Aucun don ne correspond à ces filtres.</Message>}

            {!chargement && !erreur && affiches.length > 0 && (
                <>
                    <p className="note">{affiches.length} don(s) · {montant(total)} payés</p>
                    <ul className="liste-dons">
                        {affiches.map((d) => <DonGere key={d.id} don={d} nomAnimal={nomAnimal} apresAnnulation={() => setEssai(essai + 1)} />)}
                    </ul>
                </>
            )}
        </section>
    )
}

function DonGere({ don, nomAnimal, apresAnnulation }) {
    const [confirmation, setConfirmation] = useState(false)
    const [envoi, setEnvoi] = useState(false)
    const [erreur, setErreur] = useState('')

    async function annuler() {
        setEnvoi(true)
        setErreur('')
        try {
            await api(`/api/dons/${don.id}/annuler`, { methode: 'PATCH' })
            apresAnnulation()
        } catch (e) {
            setErreur(e.message)
            setEnvoi(false)
        }
    }

    return (
        <li>
            <div className="ligne-don">
                <div>
                    <h3>{don.animalId == null ? 'Don au refuge' : `Don pour ${nomAnimal(don.animalId)}`}</h3>
                   <p className="note">{dateEnFrancais(don.dateDon)}{don.donateurEmail ? ` · ${don.donateurEmail}` : ''}</p>
                    {don.message && <p className="note">« {don.message} »</p>}
                    {don.numeroRecu && <p className="note">Reçu n° {don.numeroRecu}</p>}
                </div>
                <div className="ligne-don-droite">
                    <strong className="somme">{montant(don.montant)}</strong>
                    <span className={`etiquette ${don.statut}`}>{STATUTS_DON[don.statut] ?? don.statut}</span>
                    {don.statut === 'EN_ATTENTE' && !confirmation && (
                        <button className="bouton discret" onClick={() => setConfirmation(true)}>Annuler</button>
                    )}
                </div>
            </div>
            {confirmation && (
                <div className="confirmation">
                    <p>Annuler ce don de {montant(don.montant)} ? Il ne pourra plus être payé.</p>
                    <button className="bouton danger" onClick={annuler} disabled={envoi}>{envoi ? 'Annulation…' : 'Oui, annuler'}</button>
                    <button className="bouton discret" onClick={() => setConfirmation(false)} disabled={envoi}>Non</button>
                </div>
            )}
            {erreur && <p className="erreur-courte" role="alert">{erreur}</p>}
        </li>
    )
}
