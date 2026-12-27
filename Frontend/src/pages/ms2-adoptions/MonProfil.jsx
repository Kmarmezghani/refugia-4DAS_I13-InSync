// Page « Mon profil » : créer ou modifier son profil d'adoptant (MS2).
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Message from '../../components/Message.jsx'
import './adoptions.css'

// Les mêmes champs que ProfilRequest dans MS2.
const PROFIL_VIDE = {
  typeLogement: '',
  jardin: false,
  nbPersonnes: 1,
  enfants: false,
  autresAnimaux: false,
  experienceAnimaux: '',
  disponibilites: '',
}

export default function MonProfil() {
  const { utilisateur } = useAuth()

  const [profilId, setProfilId] = useState(null)   // null = pas encore de profil
  const [champs, setChamps] = useState(PROFIL_VIDE)
  const [chargement, setChargement] = useState(true)
  const [erreurChargement, setErreurChargement] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const [erreur, setErreur] = useState('')
  const [succes, setSucces] = useState('')

  // 1) À l'ouverture : on cherche le profil de la personne connectée.
  useEffect(() => {
    api(`/api/profils/client/${utilisateur.id}`)
      .then(remplir)
      .catch((e) => {
        // 404 = elle n'a pas encore de profil : on laisse le formulaire vide.
        if (e.status !== 404) setErreurChargement(e.message)
      })
      .finally(() => setChargement(false))
  }, [utilisateur.id])

  function remplir(profil) {
    setProfilId(profil.id)
    setChamps({
      typeLogement: profil.typeLogement,
      jardin: profil.jardin,
      nbPersonnes: profil.nbPersonnes,
      enfants: profil.enfants,
      autresAnimaux: profil.autresAnimaux,
      experienceAnimaux: profil.experienceAnimaux ?? '',
      disponibilites: profil.disponibilites ?? '',
    })
  }

  // 2) À chaque modification d'un champ : on garde les autres et on change celui-là.
  function modifier(evenement) {
    const { name, type, value, checked } = evenement.target
    setChamps({ ...champs, [name]: type === 'checkbox' ? checked : value })
    setSucces('')
  }

  // 3) Au clic sur « Enregistrer » : POST pour créer, PUT pour modifier.
  async function enregistrer(evenement) {
    evenement.preventDefault()   // empêche le navigateur de recharger la page
    setEnvoi(true)
    setErreur('')
    setSucces('')

    try {
      const corps = { ...champs, nbPersonnes: Number(champs.nbPersonnes) }
      const profil = profilId
        ? await api(`/api/profils/${profilId}`, { methode: 'PUT', corps })
        : await api('/api/profils', { methode: 'POST', corps })
      remplir(profil)
      setSucces('Profil enregistré.')
    } catch (e) {
      setErreur(e.message)
    } finally {
      setEnvoi(false)
    }
  }

  if (chargement) return <p className="page chargement" role="status">Chargement de votre profil…</p>

  if (erreurChargement) {
    return (
      <section className="page">
        <h1>Mon profil</h1>
        <Message type="erreur" action={<button className="bouton discret" onClick={() => window.location.reload()}>Réessayer</button>}>
          {erreurChargement}
        </Message>
      </section>
    )
  }

  return (
    <section className="page">
      <h1>Mon profil</h1>
      <p>Le refuge utilise ces réponses pour vérifier que l'animal et votre foyer se conviennent.</p>

      <form className="formulaire" onSubmit={enregistrer}>
        <fieldset>
          <legend>Votre logement</legend>
          <div className="choix">
            <label>
              <input type="radio" name="typeLogement" value="APPARTEMENT" required
                     checked={champs.typeLogement === 'APPARTEMENT'} onChange={modifier} />
              Appartement
            </label>
            <label>
              <input type="radio" name="typeLogement" value="MAISON"
                     checked={champs.typeLogement === 'MAISON'} onChange={modifier} />
              Maison
            </label>
          </div>
          <label className="case">
            <input type="checkbox" name="jardin" checked={champs.jardin} onChange={modifier} />
            J'ai un jardin
          </label>
        </fieldset>

        <fieldset>
          <legend>Votre foyer</legend>
          <label className="champ court">
            Nombre de personnes
            <input type="number" name="nbPersonnes" min="1" max="50" required
                   value={champs.nbPersonnes} onChange={modifier} />
          </label>
          <label className="case">
            <input type="checkbox" name="enfants" checked={champs.enfants} onChange={modifier} />
            Il y a des enfants
          </label>
          <label className="case">
            <input type="checkbox" name="autresAnimaux" checked={champs.autresAnimaux} onChange={modifier} />
            Il y a déjà d'autres animaux
          </label>
        </fieldset>

        <fieldset>
          <legend>Vous et les animaux</legend>
          <label className="champ">
            Votre expérience (facultatif)
            <textarea name="experienceAnimaux" rows="3" maxLength="255"
                      value={champs.experienceAnimaux} onChange={modifier} />
          </label>
          <label className="champ">
            Vos disponibilités (facultatif)
            <input type="text" name="disponibilites" maxLength="255"
                   value={champs.disponibilites} onChange={modifier} />
          </label>
        </fieldset>

        {erreur && <Message type="erreur">{erreur}</Message>}
        {succes && <Message type="succes" action={<Link to="/animaux">Voir les animaux</Link>}>{succes}</Message>}

        <button className="bouton" type="submit" disabled={envoi}>
          {envoi ? 'Enregistrement…' : 'Enregistrer mon profil'}
        </button>
      </form>
    </section>
  )
}
