// Bouton « Adopter » (MS2), affiché sous chaque animal disponible.
// Utilisation : <BoutonAdopter animal={animal} />
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import './adoptions.css'

export default function BoutonAdopter({ animal }) {
  const { etat, connecte, utilisateur, aLeRole, seConnecter } = useAuth()
  // etape : "depart", "confirmation", "envoi", "envoyee" ou "sansProfil"
  const [etape, setEtape] = useState('depart')
  const [erreur, setErreur] = useState('')

  // Seul un animal disponible peut être adopté, et le personnel ne dépose pas de demande.
  if (animal.statut !== 'DISPONIBLE' || aLeRole('PERSONNEL')) return null

  if (!connecte) {
    return etat === 'pret'
      ? <button className="bouton discret adopter" onClick={() => seConnecter()} aria-label={`Se connecter pour adopter ${animal.nom}`}>Se connecter pour adopter</button>
      : null
  }

  async function envoyer() {
    setEtape('envoi')
    setErreur('')
    try {
      // Le profil est nécessaire pour calculer la compatibilité.
      await api(`/api/profils/client/${utilisateur.id}`)
    } catch (e) {
      if (e.status === 404) {
        setEtape('sansProfil')
      } else {
        setErreur(e.message)
        setEtape('depart')
      }
      return
    }

    try {
      await api('/api/demandes', { methode: 'POST', corps: { animalId: animal.id } })
      setEtape('envoyee')
    } catch (e) {
      setErreur(e.message)   // par exemple : une demande existe déjà (409)
      setEtape('depart')
    }
  }

  if (etape === 'envoyee') {
    return <p className="adopter reussi" role="status">Demande envoyée. <Link to="/mes-demandes">Suivre ma demande</Link></p>
  }

  if (etape === 'sansProfil') {
    return <p className="adopter" role="status">Il manque votre profil. <Link to="/mon-profil">Compléter mon profil</Link></p>
  }

  if (etape === 'confirmation' || etape === 'envoi') {
    return (
      <div className="adopter confirmation">
        <p>Demander à adopter {animal.nom} ?</p>
        <button className="bouton" onClick={envoyer} disabled={etape === 'envoi'}>
          {etape === 'envoi' ? 'Envoi…' : 'Envoyer la demande'}
        </button>
        <button className="bouton discret" onClick={() => setEtape('depart')} disabled={etape === 'envoi'}>Retour</button>
      </div>
    )
  }

  return (
    <div className="adopter">
      <button className="bouton discret" onClick={() => { setErreur(''); setEtape('confirmation') }} aria-label={`Adopter ${animal.nom}`}>Adopter</button>
      {erreur && <p className="erreur-courte" role="alert">{erreur}</p>}
    </div>
  )
}
