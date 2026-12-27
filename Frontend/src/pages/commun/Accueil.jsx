// Page d'accueil : présente tout le refuge, pas seulement les adoptions.
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import Maison from '../../components/Maison.jsx'

const ACTIONS = [
  { titre: 'Adopter', texte: 'Choisissez un animal, déposez votre demande et suivez-la jusqu’à son arrivée chez vous.', lien: 'Voir les animaux', vers: '/animaux' },
  { titre: 'Rencontrer', texte: 'Réservez une visite, ou venez à une journée d’adoption ou à un atelier.', lien: 'Voir les visites et événements', vers: '/visites' },
  { titre: 'Donner', texte: 'Un don aide à payer la nourriture et les soins. Vous recevez un reçu.', lien: 'Faire un don', vers: '/dons' },
  { titre: 'Parrainer', texte: 'Soutenez un animal chaque mois, même si vous ne pouvez pas l’accueillir.', lien: 'Parrainer un animal', vers: '/dons' },
]

export default function Accueil() {
  const [animaux, setAnimaux] = useState([])
  const [evenements, setEvenements] = useState([])

  useEffect(() => {
    // Si MS1 ou MS6 est arrêté, sa partie est masquée et le reste de l'accueil s'affiche.
    api('/api/animaux?statut=DISPONIBLE&page=0&size=6')
      .then((page) => setAnimaux(page?.content ?? []))
      .catch(() => setAnimaux([]))

    api('/api/evenements?aVenir=true')
      .then((resultat) => {
        const liste = Array.isArray(resultat) ? resultat : resultat?.content ?? []
        setEvenements(liste.filter((e) => e.statut !== 'ANNULE').sort((a, b) => new Date(a.date) - new Date(b.date)).slice(0, 3))
      })
      .catch(() => setEvenements([]))
  }, [])

  return (
    <>
      <section className="accueil">
        <div className="accueil-texte">
          <h1>Chaque geste leur ouvre une porte.</h1>
          <p>Adoptez un animal, venez à nos événements, faites un don ou devenez parrain. Au refuge, il y a plusieurs façons d'aider.</p>
          <div className="accueil-actions">
            <Link className="bouton clair" to="/animaux">Voir les animaux</Link>
            <Link className="bouton contour" to="/dons">Faire un don</Link>
          </div>
        </div>
        {animaux.length > 0 && (
          <ul className="rue" aria-label="Animaux à adopter">
            {animaux.map((animal) => (
              <li key={animal.id}>
                <Maison nom={animal.nom} photo={animal.photoPrincipale} />
                <span>{animal.nom}</span>
              </li>
            ))}
          </ul>
        )}
      </section>

      <div className="page">
        <section>
          <h2>Comment aider le refuge</h2>
          <ul className="aider">
            {ACTIONS.map((action) => (
              <li key={action.titre}>
                <h3>{action.titre}</h3>
                <p>{action.texte}</p>
                <Link to={action.vers}>{action.lien}</Link>
              </li>
            ))}
          </ul>
        </section>

        {evenements.length > 0 && (
          <section className="bloc">
            <h2>Prochains événements</h2>
            <ul className="evenements">
              {evenements.map((e) => {
                const date = new Date(e.date)
                return (
                  <li key={e.id}>
                    <time dateTime={e.date}>
                      <strong>{date.getDate()}</strong> {date.toLocaleDateString('fr-FR', { month: 'short' })}
                    </time>
                    <div>
                      <h3>{e.titre}</h3>
                      <p>{e.lieu}</p>
                      {e.placesRestantes != null && (
                        <p className="note">{e.placesRestantes > 0 ? `${e.placesRestantes} ${e.placesRestantes > 1 ? "places restantes" : "place restante"}` : 'Complet, inscription en liste d’attente'}</p>
                      )}
                    </div>
                  </li>
                )
              })}
            </ul>
          </section>
        )}
      </div>
    </>
  )
}
