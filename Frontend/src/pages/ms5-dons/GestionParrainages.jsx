// Page du personnel : tous les parrainages, suspendre, reprendre ou terminer avec un motif (MS5).
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { STATUTS_PARRAINAGE, dateEnFrancais, montant, useAnimaux } from './outils.js'
import './dons.css'

export default function GestionParrainages() {
    const { animaux, nomAnimal } = useAnimaux()
    const [parrainages, setParrainages] = useState([])
    const [animalId, setAnimalId] = useState('')
    const [statut, setStatut] = useState('')
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)

    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')
        const filtres = new URLSearchParams()
        if (animalId) filtres.set('animalId', animalId)
        if (statut) filtres.set('statut', statut)
        const suite = filtres.toString()
        api(`/api/parrainages${suite ? `?${suite}` : ''}`)
            .then((resultat) => actif && setParrainages(resultat ?? []))
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))
        return () => { actif = false }
    }, [animalId, statut, essai])

    return (
        <section className="page">
            <div className="titre-rang">
                <h1>Parrainages</h1>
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
                        {Object.entries(STATUTS_PARRAINAGE).map(([valeur, texte]) => <option key={valeur} value={valeur}>{texte}</option>)}
                    </select>
                </label>
            </div>

            {chargement && <p className="chargement" role="status">Chargement des parrainages…</p>}

            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>
                    {erreur}
                </Message>
            )}

            {!chargement && !erreur && parrainages.length === 0 && <Message>Aucun parrainage ne correspond à ces filtres.</Message>}

            {!chargement && !erreur && parrainages.length > 0 && (
                <ul className="liste-dons">
                    {parrainages.map((p) => <ParrainageGere key={p.id} parrainage={p} nomAnimal={nomAnimal} apresChangement={() => setEssai(essai + 1)} />)}
                </ul>
            )}
        </section>
    )
}

function ParrainageGere({ parrainage, nomAnimal, apresChangement }) {
    const [finOuverte, setFinOuverte] = useState(false)
    const [motif, setMotif] = useState('')
    const [envoi, setEnvoi] = useState(false)
    const [erreur, setErreur] = useState('')

    async function changer(nouveau, motifEnvoye) {
        setEnvoi(true)
        setErreur('')
        try {
            await api(`/api/parrainages/${parrainage.id}/statut`, {
                methode: 'PATCH',
                corps: { statut: nouveau, motif: motifEnvoye ?? null },
            })
            apresChangement()
        } catch (e) {
            setErreur(e.message)
            setEnvoi(false)
        }
    }

    const termine = parrainage.statut === 'TERMINE'

    return (
        <li>
            <div className="ligne-don">
                <div>
                    <h3>{nomAnimal(parrainage.animalId)}</h3>
                                      <p className="note">
                        {parrainage.donateurEmail ? `${parrainage.donateurEmail} · ` : ''}Depuis le {dateEnFrancais(parrainage.dateDebut)}
                        {parrainage.dateFin ? ` · terminé le ${dateEnFrancais(parrainage.dateFin)}` : ''}
                    </p>
                </div>
                <div className="ligne-don-droite">
                    <strong className="somme">{montant(parrainage.montantMensuel)} / mois</strong>
                    <span className={`etiquette ${parrainage.statut}`}>{STATUTS_PARRAINAGE[parrainage.statut] ?? parrainage.statut}</span>
                </div>
            </div>

            {!termine && !finOuverte && (
                <div className="actions">
                    {parrainage.statut === 'ACTIF' && <button className="bouton discret" onClick={() => changer('SUSPENDU')} disabled={envoi}>Suspendre</button>}
                    {parrainage.statut === 'SUSPENDU' && <button className="bouton discret" onClick={() => changer('ACTIF')} disabled={envoi}>Reprendre</button>}
                    <button className="bouton discret" onClick={() => setFinOuverte(true)} disabled={envoi}>Terminer</button>
                </div>
            )}

            {finOuverte && (
                <div className="confirmation fin-parrainage">
                    <p>Terminer ce parrainage ? Le parrain sera prévenu par une notification.</p>
                    <label className="champ-motif">
                        Motif (facultatif)
                        <input value={motif} maxLength="200" onChange={(e) => setMotif(e.target.value)} placeholder="Parrainage terminé par le refuge" />
                    </label>
                    <button className="bouton danger" onClick={() => changer('TERMINE', motif.trim() || null)} disabled={envoi}>{envoi ? 'Envoi…' : 'Terminer le parrainage'}</button>
                    <button className="bouton discret" onClick={() => setFinOuverte(false)} disabled={envoi}>Annuler</button>
                </div>
            )}

            {erreur && <p className="erreur-courte" role="alert">{erreur}</p>}
        </li>
    )
}
