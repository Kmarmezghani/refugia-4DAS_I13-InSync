// Exemple complet d'une page qui lit des données : à prendre comme modèle.
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Maison from '../../components/Maison.jsx'
import Message from '../../components/Message.jsx'
import BoutonAdopter from '../ms2-adoptions/BoutonAdopter.jsx'

const ESPECES = { CHIEN: 'Chien', CHAT: 'Chat', LAPIN: 'Lapin', OISEAU: 'Oiseau', AUTRE: 'Autre' }
const STATUTS = {
  DISPONIBLE: 'À adopter', RESERVE: 'Réservé', EN_ACCUEIL: "En famille d'accueil",
  EN_SOINS: 'En soins', ADOPTE: 'Adopté',
}

export default function ListeAnimaux() {
  // useState : les valeurs que la page retient. Quand elles changent, l'écran se met à jour.
  const [animaux, setAnimaux] = useState([])
  const [espece, setEspece] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [chargement, setChargement] = useState(true)
  const [erreur, setErreur] = useState('')
  const [essai, setEssai] = useState(0)

  // useEffect : s'exécute à l'ouverture de la page, puis à chaque changement de espece, page ou essai.
  useEffect(() => {
    let actif = true
    setChargement(true)
    setErreur('')
    const filtre = espece ? `&espece=${espece}` : ''

    api(`/api/animaux?page=${page}&size=12${filtre}`)
      .then((resultat) => {
        if (!actif) return
        setAnimaux(resultat?.content ?? [])
        setTotalPages(resultat?.totalPages ?? 0)
      })
      .catch((e) => actif && setErreur(e.message))
      .finally(() => actif && setChargement(false))

    return () => { actif = false }   // ignore une réponse arrivée trop tard
  }, [espece, page, essai])

  return (
    <section className="page">
      <div className="titre-rang">
        <h1>Les animaux du refuge</h1>
        <label className="filtre">
          Espèce
          <select value={espece} onChange={(e) => { setEspece(e.target.value); setPage(0) }}>
            <option value="">Toutes</option>
            {Object.entries(ESPECES).map(([valeur, texte]) => <option key={valeur} value={valeur}>{texte}</option>)}
          </select>
        </label>
      </div>

      {chargement && <p className="chargement" role="status">Chargement des animaux…</p>}

      {!chargement && erreur && (
        <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>
          {erreur}
        </Message>
      )}

      {!chargement && !erreur && animaux.length === 0 && (
        <Message>{espece ? 'Aucun animal de cette espèce. Choisissez « Toutes » pour voir les autres.' : "Aucun animal n'est enregistré pour le moment."}</Message>
      )}

      {!chargement && !erreur && animaux.length > 0 && (
        <>
          <ul className="animaux">
            {animaux.map((animal) => (
              <li key={animal.id}>
                <Maison nom={animal.nom} photo={animal.photoPrincipale} />
                <div>
                  <h2>{animal.nom}</h2>
                  <p>{[ESPECES[animal.espece] ?? animal.espece, animal.race].filter(Boolean).join(', ')}</p>
                  <span className={`statut ${animal.statut}`}>{STATUTS[animal.statut] ?? animal.statut}</span>
                  <BoutonAdopter animal={animal} />
                </div>
              </li>
            ))}
          </ul>

          {totalPages > 1 && (
            <nav className="pagination" aria-label="Pages">
              <button className="bouton discret" disabled={page === 0} onClick={() => setPage(page - 1)}>Précédente</button>
              <span>Page {page + 1} sur {totalPages}</span>
              <button className="bouton discret" disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)}>Suivante</button>
            </nav>
          )}
        </>
      )}
    </section>
  )
}
