// Page « Mes demandes » : suivre et annuler ses demandes d'adoption (MS2).
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Maison from '../../components/Maison.jsx'
import Message from '../../components/Message.jsx'
import './adoptions.css'

// Le chemin normal d'une demande, dans l'ordre.
const PARCOURS = [
  { statut: 'EN_ATTENTE', texte: 'Envoyée' },
  { statut: 'EN_ETUDE', texte: "À l'étude" },
  { statut: 'ACCEPTEE', texte: 'Acceptée' },
  { statut: 'FINALISEE', texte: 'Adoption finalisée' },
]

// Les mêmes règles que dans DemandeService : ces statuts peuvent encore être annulés.
const ANNULABLES = ['EN_ATTENTE', 'EN_ETUDE', 'ACCEPTEE']

function dateEnFrancais(date) {
  return date ? new Date(date).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' }) : ''
}

export default function MesDemandes() {
  const { utilisateur } = useAuth()
  const [demandes, setDemandes] = useState([])
  const [animaux, setAnimaux] = useState({})   // { 5: { nom: 'loki', ... } }
  const [chargement, setChargement] = useState(true)
  const [erreur, setErreur] = useState('')
  const [essai, setEssai] = useState(0)

  useEffect(() => {
    let actif = true

    async function charger() {
      setChargement(true)
      setErreur('')
      try {
        // 1) MS2 donne les demandes, qui ne contiennent que l'animalId.
        const liste = await api(`/api/demandes/client/${utilisateur.id}`)
        // 2) MS1 donne le nom de chaque animal. S'il est arrêté, la page s'affiche quand même.
        const ids = [...new Set(liste.map((d) => d.animalId))]
        const reponses = await Promise.allSettled(ids.map((id) => api(`/api/animaux/${id}`)))
        if (!actif) return

        const trouves = {}
        reponses.forEach((r, i) => { if (r.status === 'fulfilled' && r.value) trouves[ids[i]] = r.value })
        setAnimaux(trouves)
        setDemandes([...liste].sort((a, b) => b.id - a.id))   // la plus récente en premier
      } catch (e) {
        if (actif) setErreur(e.message)
      } finally {
        if (actif) setChargement(false)
      }
    }

    charger()
    return () => { actif = false }
  }, [utilisateur.id, essai])

  // Remplace dans la liste la demande qui vient de changer.
  function remplacer(nouvelle) {
    setDemandes((liste) => liste.map((d) => (d.id === nouvelle.id ? nouvelle : d)))
  }

  return (
    <section className="page">
      <h1>Mes demandes</h1>

      {chargement && <p className="chargement" role="status">Chargement de vos demandes…</p>}

      {!chargement && erreur && (
        <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>
          {erreur}
        </Message>
      )}

      {!chargement && !erreur && demandes.length === 0 && (
        <Message action={<Link className="bouton" to="/animaux">Voir les animaux</Link>}>
          Vous n'avez pas encore de demande. Choisissez un animal pour commencer.
        </Message>
      )}

      {!chargement && !erreur && demandes.length > 0 && (
        <ul className="demandes">
          {demandes.map((demande) => (
            <Demande key={demande.id} demande={demande} animal={animaux[demande.animalId]} apresAnnulation={remplacer} />
          ))}
        </ul>
      )}
    </section>
  )
}

// Une seule demande de la liste.
function Demande({ demande, animal, apresAnnulation }) {
  const [confirmation, setConfirmation] = useState(false)
  const [envoi, setEnvoi] = useState(false)
  const [erreur, setErreur] = useState('')

  const nom = animal?.nom ?? `Animal n° ${demande.animalId}`
  const position = PARCOURS.findIndex((e) => e.statut === demande.statut)   // -1 si refusée ou annulée

  async function annuler() {
    setEnvoi(true)
    setErreur('')
    try {
      apresAnnulation(await api(`/api/demandes/${demande.id}`, { methode: 'DELETE' }))
      setConfirmation(false)
    } catch (e) {
      setErreur(e.message)
    } finally {
      setEnvoi(false)
    }
  }

  return (
    <li>
      <Maison nom={animal?.nom} photo={animal?.photoPrincipale ?? animal?.photos?.find((p) => p.principale)} />
      <div className="demande-contenu">
        <h2>{nom}</h2>
        <p className="note">Demande envoyée le {dateEnFrancais(demande.dateCreation)}</p>

        {position >= 0 && (
          <ol className="parcours" aria-label={`Avancement : ${PARCOURS[position].texte}`}>
            {PARCOURS.map((etape, i) => (
              <li key={etape.statut} className={i <= position ? 'fait' : ''} aria-current={i === position ? 'step' : undefined}>
                {etape.texte}
              </li>
            ))}
          </ol>
        )}

        {demande.statut === 'REFUSEE' && (
          <p><strong>Demande refusée</strong> le {dateEnFrancais(demande.dateDecision)}. Motif : {demande.motifRefus}</p>
        )}
        {demande.statut === 'ANNULEE' && <p><strong>Demande annulée</strong></p>}

        {ANNULABLES.includes(demande.statut) && !confirmation && (
          <button className="bouton discret" onClick={() => setConfirmation(true)} aria-label={`Annuler la demande pour ${nom}`}>Annuler la demande</button>
        )}
        {ANNULABLES.includes(demande.statut) && confirmation && (
          <div className="confirmation">
            <p>Annuler la demande pour {nom} ? Vous ne pourrez pas la rouvrir.</p>
            <button className="bouton danger" onClick={annuler} disabled={envoi}>{envoi ? 'Annulation…' : 'Oui, annuler'}</button>
            <button className="bouton discret" onClick={() => setConfirmation(false)} disabled={envoi}>Garder la demande</button>
          </div>
        )}
        {erreur && <p className="erreur-courte" role="alert">{erreur}</p>}
      </div>
    </li>
  )
}
