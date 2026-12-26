// Bouton « Imprimer le reçu » : ouvre le reçu dans une fenêtre, puis l'impression du navigateur
// (on peut aussi choisir « Enregistrer en PDF »). Le reçu utilise les données déjà reçues de MS5.
// createPortal place la fenêtre directement dans <body>, au-dessus de toute la page.
import { useEffect, useState } from 'react'
import { createPortal } from 'react-dom'
import { useAuth } from '../../auth/AuthContext.jsx'
import { MODES_PAIEMENT, dateEnFrancais, montant } from './outils.js'

export default function BoutonRecu({ numero, somme, date, objet, mode }) {
    const [ouvert, setOuvert] = useState(false)

    if (!numero) return null

    return (
        <>
            <button className="lien" onClick={() => setOuvert(true)}>Imprimer le reçu</button>
            {ouvert && createPortal(
                <FenetreRecu numero={numero} somme={somme} date={date} objet={objet} mode={mode} onFermer={() => setOuvert(false)} />,
                document.body,
            )}
        </>
    )
}

function FenetreRecu({ numero, somme, date, objet, mode, onFermer }) {
    const { utilisateur } = useAuth()

    // La touche Échap ferme la fenêtre.
    useEffect(() => {
        const touche = (e) => e.key === 'Escape' && onFermer()
        window.addEventListener('keydown', touche)
        return () => window.removeEventListener('keydown', touche)
    }, [onFermer])

    return (
        <div className="recu-fond" role="dialog" aria-modal="true" aria-label={`Reçu n° ${numero}`}>
            <div className="recu-fenetre">
                <article className="recu-a-imprimer">
                    <header className="recu-entete">
                        <img src="/logo.svg" alt="" width="48" height="48" />
                        <div>
                            <p className="recu-refuge">Refugia</p>
                            <p className="note">Refuge pour animaux</p>
                        </div>
                    </header>

                    <h2>Reçu de paiement</h2>
                    <p className="recu-numero">N° {numero}</p>

                    <dl className="recu-details">
                        <div><dt>Date</dt><dd>{dateEnFrancais(date)}</dd></div>
                        {utilisateur && <div><dt>Donateur</dt><dd>{utilisateur.nom}{utilisateur.email ? ` (${utilisateur.email})` : ''}</dd></div>}
                        <div><dt>Objet</dt><dd>{objet}</dd></div>
                        {mode && <div><dt>Moyen de paiement</dt><dd>{MODES_PAIEMENT[mode] ?? mode}</dd></div>}
                        <div className="recu-total"><dt>Montant</dt><dd>{montant(somme)}</dd></div>
                    </dl>

                    <p className="recu-merci">Merci pour votre générosité envers les animaux du refuge.</p>
                    <p className="note">Paiement simulé dans le cadre du projet Refugia.</p>
                </article>

                <div className="actions recu-boutons">
                    <button className="bouton" onClick={() => window.print()}>Imprimer</button>
                    <button className="bouton discret" onClick={onFermer}>Fermer</button>
                </div>
            </div>
        </div>
    )
}