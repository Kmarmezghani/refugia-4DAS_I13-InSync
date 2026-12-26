// Les parrainages de la personne connectée, avec le paiement du mois et l'historique des paiements.
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import ChoixPaiement from './ChoixPaiement.jsx'
import BoutonRecu from './Recu.jsx'
import { MODES_PAIEMENT, STATUTS_PARRAINAGE, dateEnFrancais, montant } from './outils.js'

export default function MesParrainages({ version, nomAnimal, apresChangement }) {
    const [parrainages, setParrainages] = useState([])
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)

    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')
        api('/api/parrainages/mes-parrainages')
            .then((resultat) => actif && setParrainages(resultat ?? []))
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))
        return () => { actif = false }
    }, [version, essai])

    return (
        <section className="bloc">
            <h2>Mes parrainages</h2>

            {chargement && <p className="chargement" role="status">Chargement de vos parrainages…</p>}

            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>
                    {erreur}
                </Message>
            )}

            {!chargement && !erreur && parrainages.length === 0 && <Message>Vous ne parrainez aucun animal pour le moment.</Message>}

            {!chargement && !erreur && parrainages.length > 0 && (
                <ul className="liste-dons">
                    {parrainages.map((p) => <UnParrainage key={p.id} parrainage={p} nomAnimal={nomAnimal} apresChangement={apresChangement} />)}
                </ul>
            )}
        </section>
    )
}

function UnParrainage({ parrainage, nomAnimal, apresChangement }) {
    const [paiementOuvert, setPaiementOuvert] = useState(false)
    const [recu, setRecu] = useState(null)
    const [historique, setHistorique] = useState(null)
    const [erreurHistorique, setErreurHistorique] = useState('')

    const objetPaiement = `Parrainage de ${nomAnimal(parrainage.animalId)} (paiement mensuel)`

    async function payer(mode) {
        const resultat = await api(`/api/parrainages/${parrainage.id}/paiements`, { methode: 'POST', corps: { modePaiement: mode } })
        setRecu(resultat)
        setPaiementOuvert(false)
        setHistorique(null)
        apresChangement()
    }

    async function basculerHistorique() {
        if (historique) return setHistorique(null)
        setErreurHistorique('')
        try {
            setHistorique((await api(`/api/parrainages/${parrainage.id}/paiements`)) ?? [])
        } catch (e) {
            setErreurHistorique(e.message)
        }
    }

    return (
        <li>
            <div className="ligne-don">
                <div>
                    <h3>{nomAnimal(parrainage.animalId)}</h3>
                    <p className="note">
                        Depuis le {dateEnFrancais(parrainage.dateDebut)}
                        {parrainage.dateFin ? ` · terminé le ${dateEnFrancais(parrainage.dateFin)}` : ''}
                    </p>
                </div>
                <div className="ligne-don-droite">
                    <strong className="somme">{montant(parrainage.montantMensuel)} / mois</strong>
                    <span className={`etiquette ${parrainage.statut}`}>{STATUTS_PARRAINAGE[parrainage.statut] ?? parrainage.statut}</span>
                </div>
            </div>

            <div className="actions">
                {parrainage.statut === 'ACTIF' && !paiementOuvert && (
                    <button className="bouton discret" onClick={() => { setRecu(null); setPaiementOuvert(true) }}>Payer ce mois</button>
                )}
                <button className="bouton discret" onClick={basculerHistorique}>{historique ? 'Masquer les paiements' : 'Voir les paiements'}</button>
            </div>

            {paiementOuvert && <ChoixPaiement montantAPayer={parrainage.montantMensuel} onPayer={payer} onAnnuler={() => setPaiementOuvert(false)} />}
            {recu && (
                <Message type="succes" action={<BoutonRecu numero={recu.numeroRecu} somme={recu.montant} date={recu.datePaiement} objet={objetPaiement} mode={recu.modePaiement} />}>
                    Merci ! Le mois est payé. Reçu n° <strong>{recu.numeroRecu}</strong>.
                </Message>
            )}
            {erreurHistorique && <p className="erreur-courte" role="alert">{erreurHistorique}</p>}

            {historique && (historique.length === 0
                ? <p className="note">Aucun paiement pour ce parrainage.</p>
                : (
                    <ul className="historique">
                        {historique.map((pa) => (
                            <li key={pa.id}>
                                <span>{dateEnFrancais(pa.datePaiement)}</span>
                                <span>{montant(pa.montant)}</span>
                                <span>{MODES_PAIEMENT[pa.modePaiement] ?? pa.modePaiement}</span>
                                <span>Reçu n° {pa.numeroRecu}</span>
                                <BoutonRecu numero={pa.numeroRecu} somme={pa.montant} date={pa.datePaiement} objet={objetPaiement} mode={pa.modePaiement} />
                            </li>
                        ))}
                    </ul>
                ))}
        </li>
    )
}