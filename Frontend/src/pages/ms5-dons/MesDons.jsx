// Les dons de la personne connectée (GET /api/dons/mes-dons : MS5 lit son identifiant dans le jeton).
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import ChoixPaiement from './ChoixPaiement.jsx'
import BoutonRecu from './Recu.jsx'
import { STATUTS_DON, dateEnFrancais, montant } from './outils.js'

export default function MesDons({ version, nomAnimal, apresChangement }) {
    const [dons, setDons] = useState([])
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)

    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')
        api('/api/dons/mes-dons')
            .then((resultat) => actif && setDons(resultat ?? []))
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))
        return () => { actif = false }
    }, [version, essai])

    return (
        <section className="bloc">
            <h2>Mes dons</h2>

            {chargement && <p className="chargement" role="status">Chargement de vos dons…</p>}

            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>
                    {erreur}
                </Message>
            )}

            {!chargement && !erreur && dons.length === 0 && <Message>Vous n'avez pas encore fait de don.</Message>}

            {!chargement && !erreur && dons.length > 0 && (
                <ul className="liste-dons">
                    {dons.map((d) => <UnDon key={d.id} don={d} nomAnimal={nomAnimal} apresChangement={apresChangement} />)}
                </ul>
            )}
        </section>
    )
}

function UnDon({ don, nomAnimal, apresChangement }) {
    const [paiementOuvert, setPaiementOuvert] = useState(false)

    async function payer(mode) {
        await api(`/api/dons/${don.id}/paiements`, { methode: 'POST', corps: { modePaiement: mode } })
        setPaiementOuvert(false)
        apresChangement()
    }

    const objet = don.animalId == null ? 'Don au refuge' : `Don pour ${nomAnimal(don.animalId)}`

    return (
        <li>
            <div className="ligne-don">
                <div>
                    <h3>{objet}</h3>
                    <p className="note">{dateEnFrancais(don.dateDon)}{don.message ? ` · « ${don.message} »` : ''}</p>
                    {don.numeroRecu && (
                        <p className="note">
                            Reçu n° {don.numeroRecu} · <BoutonRecu numero={don.numeroRecu} somme={don.montant} date={don.dateDon} objet={objet} />
                        </p>
                    )}
                </div>
                <div className="ligne-don-droite">
                    <strong className="somme">{montant(don.montant)}</strong>
                    <span className={`etiquette ${don.statut}`}>{STATUTS_DON[don.statut] ?? don.statut}</span>
                    {don.statut === 'EN_ATTENTE' && !paiementOuvert && (
                        <button className="bouton discret" onClick={() => setPaiementOuvert(true)}>Payer</button>
                    )}
                </div>
            </div>
            {paiementOuvert && <ChoixPaiement montantAPayer={don.montant} onPayer={payer} onAnnuler={() => setPaiementOuvert(false)} />}
        </li>
    )
}