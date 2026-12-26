// Page du personnel : étudier, accepter, refuser et finaliser les demandes (MS2).
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Maison from '../../components/Maison.jsx'
import Message from '../../components/Message.jsx'
import './adoptions.css'

const STATUTS = {
  EN_ATTENTE: 'À traiter',
  EN_ETUDE: "À l'étude",
  ACCEPTEE: 'Acceptées',
  FINALISEE: 'Finalisées',
  REFUSEE: 'Refusées',
  ANNULEE: 'Annulées',
}
const ACTIFS = ['EN_ATTENTE', 'EN_ETUDE', 'ACCEPTEE']
const STATUTS_ANIMAL = { RESERVE: 'réservé', EN_ACCUEIL: "en famille d'accueil", EN_SOINS: 'en soins', ADOPTE: 'déjà adopté' }

function dateEnFrancais(date) {
  return date ? new Date(date).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' }) : ''
}

export default function GestionDemandes() {
  const [demandes, setDemandes] = useState([])
  const [animaux, setAnimaux] = useState({})
  const [filtre, setFiltre] = useState('EN_ATTENTE')
  const [info, setInfo] = useState('')
  const [chargement, setChargement] = useState(true)
  const [erreur, setErreur] = useState('')
  const [essai, setEssai] = useState(0)

  useEffect(() => {
    let actif = true

    async function charger() {
      setChargement(true)
      setErreur('')
      try {
        const liste = await api('/api/demandes')
        const ids = [...new Set(liste.map((d) => d.animalId))]
        const reponses = await Promise.allSettled(ids.map((id) => api(`/api/animaux/${id}`)))
        if (!actif) return

        const trouves = {}
        reponses.forEach((r, i) => { if (r.status === 'fulfilled' && r.value) trouves[ids[i]] = r.value })
        setAnimaux(trouves)
        setDemandes([...liste].sort((a, b) => a.id - b.id))   // la plus ancienne en premier
      } catch (e) {
        if (actif) setErreur(e.message)
      } finally {
        if (actif) setChargement(false)
      }
    }

    charger()
    return () => { actif = false }
  }, [essai])

  // Appelée quand une demande a changé : on la remplace et on suit la demande dans son nouvel onglet.
  function apresChangement(nouvelle, texte) {
    setDemandes((liste) => liste.map((d) => (d.id === nouvelle.id ? nouvelle : d)))
    if (nouvelle.statut === 'FINALISEE') {
      setAnimaux((a) => a[nouvelle.animalId]
        ? { ...a, [nouvelle.animalId]: { ...a[nouvelle.animalId], statut: 'ADOPTE' } }
        : a)
    }
    setFiltre(nouvelle.statut)
    setInfo(texte)
  }

  const visibles = demandes.filter((d) => d.statut === filtre)

  return (
    <section className="page">
      <div className="titre-rang">
        <h1>Demandes d'adoption</h1>
        <button className="bouton discret" onClick={() => { setInfo(''); setEssai(essai + 1) }} disabled={chargement}>Actualiser</button>
      </div>

      {chargement && <p className="chargement" role="status">Chargement des demandes…</p>}

      {!chargement && erreur && (
        <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>
          {erreur}
        </Message>
      )}

      {!chargement && !erreur && (
        <>
          <div className="onglets" role="group" aria-label="Filtrer par statut">
            {Object.entries(STATUTS).map(([statut, texte]) => (
              <button key={statut} aria-pressed={filtre === statut} onClick={() => { setFiltre(statut); setInfo('') }}>
                {texte} <span>{demandes.filter((d) => d.statut === statut).length}</span>
              </button>
            ))}
          </div>

          {info && <Message type="succes">{info}</Message>}

          {visibles.length === 0
            ? <Message>Aucune demande dans cette catégorie.</Message>
            : (
              <ul className="demandes">
                {visibles.map((d) => (
                  <DemandeATraiter key={d.id} demande={d} animal={animaux[d.animalId]} apresChangement={apresChangement} />
                ))}
              </ul>
            )}
        </>
      )}
    </section>
  )
}

// Une demande, avec les boutons autorisés pour son statut.
function DemandeATraiter({ demande, animal, apresChangement }) {
  const [ouvert, setOuvert] = useState(false)       // détail du candidat affiché ou non
  const [question, setQuestion] = useState('')      // "", "refus", "finaliser" ou "annuler"
  const [motif, setMotif] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const [erreur, setErreur] = useState('')

  const nom = animal?.nom ?? `Animal n° ${demande.animalId}`
  const actif = ACTIFS.includes(demande.statut)

  // Fait un appel à MS2 et affiche l'erreur s'il échoue.
  async function agir(appel, texte) {
    setEnvoi(true)
    setErreur('')
    try {
      apresChangement(await appel(), texte)
      setQuestion('')
    } catch (e) {
      setErreur(e.message)
    } finally {
      setEnvoi(false)   // dans tous les cas, on débloque les boutons
    }
  }

  function changerStatut(statut, texte, motifRefus) {
    const corps = motifRefus ? { statut, motifRefus } : { statut }
    return agir(() => api(`/api/demandes/${demande.id}/statut`, { methode: 'PUT', corps }), texte)
  }

  // Commencer l'étude enregistre aussi le score. S'il ne peut pas être calculé, l'étude commence quand même.
  function commencerEtude() {
    return agir(async () => {
      const nouvelle = await api(`/api/demandes/${demande.id}/statut`, { methode: 'PUT', corps: { statut: 'EN_ETUDE' } })
      try {
        const score = await api(`/api/demandes/${demande.id}/score`)
        return { ...nouvelle, scoreTotal: score.scoreTotal }
      } catch {
        return nouvelle
      }
    }, `La demande pour ${nom} est à l'étude.`)
  }

  function refuser(evenement) {
    evenement.preventDefault()
    changerStatut('REFUSEE', `Demande pour ${nom} refusée. Le client est prévenu par e-mail.`, motif.trim())
  }

  return (
    <li>
      <Maison nom={animal?.nom} photo={animal?.photos?.find((p) => p.principale)} />
      <div className="demande-contenu">
        <h2>{nom}</h2>
        <p className="note">
          Demande n° {demande.id}, reçue le {dateEnFrancais(demande.dateCreation)}
          {demande.scoreTotal != null && `. Score enregistré : ${demande.scoreTotal} sur 100`}
        </p>

        {actif && STATUTS_ANIMAL[animal?.statut] && (
          <p className="attention">Attention, cet animal est {STATUTS_ANIMAL[animal.statut]}.</p>
        )}
        {demande.statut === 'REFUSEE' && <p>Refusée le {dateEnFrancais(demande.dateDecision)}. Motif : {demande.motifRefus}</p>}

        <button className="lien" aria-expanded={ouvert} onClick={() => setOuvert(!ouvert)}>
          {ouvert ? 'Masquer le candidat' : 'Voir le candidat et la compatibilité'}
        </button>
        {ouvert && <Candidat demande={demande} />}

        {question === '' && actif && (
          <div className="actions">
            {demande.statut === 'EN_ATTENTE' && (
              <button className="bouton" disabled={envoi} onClick={commencerEtude}>Commencer l'étude</button>
            )}
            {demande.statut === 'EN_ETUDE' && (
              <>
                <button className="bouton" disabled={envoi} onClick={() => changerStatut('ACCEPTEE', `Demande pour ${nom} acceptée. Le client est prévenu par e-mail.`)}>Accepter</button>
                <button className="bouton discret" disabled={envoi} onClick={() => setQuestion('refus')}>Refuser</button>
              </>
            )}
            {demande.statut === 'ACCEPTEE' && (
              <>
                <button className="bouton" disabled={envoi} onClick={() => setQuestion('finaliser')}>Finaliser l'adoption</button>
                <button className="bouton discret" disabled={envoi} onClick={() => setQuestion('annuler')}>Annuler la demande</button>
              </>
            )}
          </div>
        )}

        {question === 'refus' && (
          <form className="refus" onSubmit={refuser}>
            <label>
              Motif du refus, envoyé au client
              <textarea rows="2" maxLength="255" required autoFocus value={motif} onChange={(e) => setMotif(e.target.value)} />
            </label>
            <div className="actions">
              <button className="bouton danger" type="submit" disabled={envoi || !motif.trim()}>{envoi ? 'Envoi…' : 'Refuser la demande'}</button>
              <button className="bouton discret" type="button" disabled={envoi} onClick={() => setQuestion('')}>Retour</button>
            </div>
          </form>
        )}

        {question === 'finaliser' && (
          <div className="confirmation">
            <p>Finaliser l'adoption de {nom} ? L'animal sera marqué comme adopté, sans retour possible.</p>
            <button className="bouton" disabled={envoi} onClick={() => changerStatut('FINALISEE', `Adoption de ${nom} finalisée. Le client est prévenu par e-mail.`)}>
              {envoi ? 'Finalisation…' : "Finaliser l'adoption"}
            </button>
            <button className="bouton discret" disabled={envoi} onClick={() => setQuestion('')}>Retour</button>
          </div>
        )}

        {question === 'annuler' && (
          <div className="confirmation">
            <p>Annuler cette demande acceptée ? Le client n'est pas prévenu automatiquement.</p>
            <button className="bouton danger" disabled={envoi} onClick={() => agir(() => api(`/api/demandes/${demande.id}`, { methode: 'DELETE' }), `Demande pour ${nom} annulée.`)}>
              {envoi ? 'Annulation…' : 'Oui, annuler'}
            </button>
            <button className="bouton discret" disabled={envoi} onClick={() => setQuestion('')}>Retour</button>
          </div>
        )}

        {erreur && <p className="erreur-courte" role="alert">{erreur}</p>}
      </div>
    </li>
  )
}

// Le profil du candidat et le détail du score, chargés seulement à l'ouverture.
function Candidat({ demande }) {
  const [profil, setProfil] = useState(null)
  const [compatibilite, setCompatibilite] = useState(null)
  const [chargement, setChargement] = useState(true)
  const [erreurs, setErreurs] = useState([])

  useEffect(() => {
    let actif = true
    Promise.allSettled([
      api(`/api/profils/client/${encodeURIComponent(demande.clientId)}`),
      api(`/api/demandes/${demande.id}/compatibilite`),
    ]).then(([p, c]) => {
      if (!actif) return
      if (p.status === 'fulfilled') setProfil(p.value)
      if (c.status === 'fulfilled') setCompatibilite(c.value)

      if (p.status === 'rejected' && p.reason.status === 404) {
        setErreurs(["Ce candidat n'a pas encore rempli son profil : le score ne peut pas être calculé."])
      } else {
        setErreurs([...new Set([p, c].filter((r) => r.status === 'rejected').map((r) => r.reason.message))])
      }
      setChargement(false)
    })
    return () => { actif = false }
  }, [demande.id, demande.clientId])

  if (chargement) return <p className="chargement" role="status">Chargement du candidat…</p>

  return (
    <div className="candidat">
      {erreurs.map((e) => <p key={e}>{e}</p>)}

      {profil && (
        <dl>
          <div><dt>Logement</dt><dd>{profil.typeLogement === 'MAISON' ? 'Maison' : 'Appartement'}, {profil.jardin ? 'avec jardin' : 'sans jardin'}</dd></div>
          <div><dt>Foyer</dt><dd>{profil.nbPersonnes} {profil.nbPersonnes > 1 ? 'personnes' : 'personne'}, {profil.enfants ? 'avec enfants' : 'sans enfants'}</dd></div>
          <div><dt>Autres animaux</dt><dd>{profil.autresAnimaux ? 'Oui' : 'Non'}</dd></div>
          <div><dt>Expérience</dt><dd>{profil.experienceAnimaux || 'Non renseignée'}</dd></div>
          <div><dt>Disponibilités</dt><dd>{profil.disponibilites || 'Non renseignées'}</dd></div>
        </dl>
      )}

      {compatibilite && (
        <div className="score">
          <p className="score-total">Compatibilité : <strong>{compatibilite.scoreTotal} sur 100</strong></p>
          <ul>
            {compatibilite.criteres.map((c) => (
              <li key={c.critere}>
                <span>{c.critere}</span>
                <meter min="0" max={c.max} value={c.points} aria-label={c.critere}>{c.points}</meter>
                <span>{c.points} sur {c.max}</span>
                <small>{c.explication}</small>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  )
}
