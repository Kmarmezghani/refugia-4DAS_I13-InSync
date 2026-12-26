// Page « Notifications » : lire ses notifications et les marquer comme lues (MS7).
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Message from '../../components/Message.jsx'
import './notifications.css'

const TAILLE = 10

function dateEnFrancais(date) {
  return date ? new Date(date).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' }) : ''
}

export default function MesNotifications() {
  const [notifications, setNotifications] = useState([])
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [chargement, setChargement] = useState(true)
  const [erreur, setErreur] = useState('')
  const [essai, setEssai] = useState(0)

  useEffect(() => {
    let actif = true
    setChargement(true)
    setErreur('')

    // MS7 reconnaît la personne grâce au jeton : pas besoin d'envoyer son identifiant.
    api(`/api/notifications/moi?page=${page}&size=${TAILLE}`)
      .then((resultat) => {
        if (!actif) return
        setNotifications(resultat?.content ?? [])
        setTotalPages(resultat?.page?.totalPages ?? resultat?.totalPages ?? 0)
      })
      .catch((e) => actif && setErreur(e.message))
      .finally(() => actif && setChargement(false))

    return () => { actif = false }
  }, [page, essai])

  // Après le clic, on change seulement cette notification à l'écran.
  function marquerCommeLue(id) {
    setNotifications((liste) => liste.map((n) => (n.id === id ? { ...n, statut: 'LUE' } : n)))
  }

  return (
    <section className="page">
      <div className="titre-rang">
        <h1>Notifications</h1>
        <button className="bouton discret" onClick={() => setEssai(essai + 1)} disabled={chargement}>Actualiser</button>
      </div>

      {chargement && <p className="chargement" role="status">Chargement de vos notifications…</p>}

      {!chargement && erreur && (
        <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>
          {erreur}
        </Message>
      )}

      {!chargement && !erreur && notifications.length === 0 && (
        <Message>Vous n'avez pas de notification. Vous serez prévenu ici quand une demande avance.</Message>
      )}

      {!chargement && !erreur && notifications.length > 0 && (
        <>
          <ul className="notifications">
            {notifications.map((n) => <Notification key={n.id} notification={n} apresLecture={marquerCommeLue} />)}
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

// Une seule notification de la liste.
function Notification({ notification, apresLecture }) {
  const { aLeRole } = useAuth()
  const [envoi, setEnvoi] = useState(false)
  const [erreur, setErreur] = useState('')

  const lue = notification.statut === 'LUE'
  const concerneAdoption = /adoption/i.test(notification.typeEvenement ?? '') && !aLeRole('PERSONNEL')

  async function lire() {
    setEnvoi(true)
    setErreur('')
    try {
      await api(`/api/notifications/${notification.id}/lue`, { methode: 'PATCH' })
      apresLecture(notification.id)
    } catch (e) {
      setErreur(e.message)
    } finally {
      setEnvoi(false)
    }
  }

  return (
    <li className={lue ? '' : 'non-lue'}>
      <div className="notification-texte">
        <h2>{notification.titre}{!lue && <span className="nouveau">Nouveau</span>}</h2>
        <p>{notification.message}</p>
        <p className="note">
          {dateEnFrancais(notification.dateCreation)}
          {concerneAdoption && <Link to="/mes-demandes">Voir mes demandes</Link>}
        </p>
        {erreur && <p className="erreur-notification" role="alert">{erreur}</p>}
      </div>
      {!lue && (
        <button className="bouton discret" onClick={lire} disabled={envoi} aria-label={`Marquer comme lue : ${notification.titre}`}>
          {envoi ? 'Envoi…' : 'Marquer comme lue'}
        </button>
      )}
    </li>
  )
}
