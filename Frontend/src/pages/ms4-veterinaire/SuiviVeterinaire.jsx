import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import keycloak from '../../auth/keycloak.js'
import Maison from '../../components/Maison.jsx'
import Message from '../../components/Message.jsx'
import { ESPECES, STATUTS } from '../ms1-animaux/constantes.js'
import DossierMedical from './DossierMedical.jsx'
import { dateFr, EtatVaccin, useLecture, Attente } from './commun.jsx'
import './veterinaire.css'

export default function SuiviVeterinaire() {
    const { aLeRole } = useAuth()
    const groupes = keycloak.tokenParsed?.groups
    const veterinaire = Array.isArray(groupes) && groupes.some(g => g === '/veterinaire' || g === 'veterinaire')
    const ecriture = aLeRole('ADMIN') || (aLeRole('PERSONNEL') && veterinaire)
    const [params] = useSearchParams()
    const animal = params.get('animal')
    const dossier = params.get('dossier')

    if (animal || dossier) {
        const id = animal || dossier
        if (!/^[1-9]\d*$/.test(id)) return <section className="page"><Message type="erreur">Identifiant invalide.</Message><Link to=".">Retour aux dossiers</Link></section>
        return <DossierMedical key={animal ? 'animal-' + animal : 'dossier-' + dossier}
                               animalId={animal} dossierId={dossier} ecriture={ecriture} admin={aLeRole('ADMIN')} />
    }

    return (
        <section className="page vet">
            <h1>Suivi vétérinaire</h1>
            <p className="note">{ecriture
                ? 'Sélectionnez un animal pour consulter son dossier ou enregistrer un soin.'
                : 'Vous pouvez consulter les dossiers. Les modifications sont réservées aux vétérinaires et aux administrateurs.'}</p>
            <Bilan />
            <div className="vet-colonnes">
                <Catalogue />
                <Rappels />
            </div>
        </section>
    )
}

function Bilan() {
    const lecture = useLecture('/api/vet/statistics')
    const bilan = lecture.data
    if (!bilan) return <Attente lecture={lecture} />
    return (
        <dl className="vet-bilan" aria-label="Bilan du refuge">
            <div><dt>Dossiers médicaux</dt><dd>{bilan.dossiers}</dd></div>
            <div><dt>Consultations</dt><dd>{bilan.consultations}</dd></div>
            <div><dt>Traitements en cours</dt><dd>{bilan.traitementsEnCours}</dd></div>
            <div><dt>Rappels d’ici 7 jours</dt><dd>{bilan.rappelsProches}</dd></div>
            <div className={bilan.rappelsEnRetard > 0 ? 'vet-retard' : ''}><dt>Rappels en retard</dt><dd>{bilan.rappelsEnRetard}</dd></div>
        </dl>
    )
}

function Catalogue() {
    const [nom, setNom] = useState('')
    const [recherche, setRecherche] = useState('')
    const [adoptes, setAdoptes] = useState(false)
    const [page, setPage] = useState(0)
    useEffect(() => {
        const timer = setTimeout(() => { setRecherche(nom.trim()); setPage(0) }, 300)
        return () => clearTimeout(timer)
    }, [nom])
    const filtre = adoptes ? '&statut=ADOPTE' : ''
    const lecture = useLecture(`/api/animaux?size=8&page=${page}&q=${encodeURIComponent(recherche)}${filtre}`)
    const animaux = lecture.data?.content ?? []
    const pages = lecture.data?.totalPages ?? 0

    return (
        <section className="vet-section">
            <h2>Dossiers médicaux</h2>
            <div className="vet-recherche">
                <label>Nom de l’animal
                    <input type="search" placeholder="Rechercher un animal" value={nom} onChange={e => setNom(e.target.value)} />
                </label>
                <label>Statut
                    <select value={adoptes ? 'adoptes' : 'refuge'} onChange={e => { setAdoptes(e.target.value === 'adoptes'); setPage(0) }}>
                        <option value="refuge">Au refuge</option>
                        <option value="adoptes">Adoptés</option>
                    </select>
                </label>
            </div>
            <Attente lecture={lecture} />
            {lecture.data && !animaux.length && <Message>Aucun animal trouvé.</Message>}
            <ul className="vet-liste">
                {animaux.map(a => (
                    <li key={a.id}>
                        <Link to={'?animal=' + a.id} className="vet-animal">
                            <Maison nom={a.nom} photo={a.photoPrincipale} />
                            <span>
                                <strong>{a.nom}</strong> <span className="note">n° {a.id}</span>
                                <span className="vet-description">{[ESPECES[a.espece] ?? a.espece, a.race, STATUTS[a.statut]].filter(Boolean).join(' · ')}</span>
                            </span>
                            <span className="vet-fleche" aria-hidden="true">→</span>
                        </Link>
                    </li>
                ))}
            </ul>
            {pages > 1 && <nav className="actions" aria-label="Pages des animaux">
                <button className="bouton discret" disabled={!page} onClick={() => setPage(page - 1)}>Précédente</button>
                <span>Page {page + 1} sur {pages}</span>
                <button className="bouton discret" disabled={page + 1 >= pages} onClick={() => setPage(page + 1)}>Suivante</button>
            </nav>}
        </section>
    )
}

function Rappels() {
    const [statut, setStatut] = useState('')
    const lecture = useLecture('/api/vet/vaccinations/reminders' + (statut ? '?statut=' + statut : ''))
    const [limite, setLimite] = useState(5)
    const [noms, setNoms] = useState({})
    const recherches = useRef(new Map())
    useEffect(() => {
        let actif = true
        const ids = new Set(lecture.data?.slice(0, limite).map(v => v.animalId).filter(Boolean))
        for (const id of ids) {
            if (!recherches.current.has(id)) {
                const requete = api('/api/animaux/' + id)
                    .then(animal => animal?.id === id ? animal.nom : null)
                    .catch(() => {
                        recherches.current.delete(id)
                        return null
                    })
                recherches.current.set(id, requete)
            }
            recherches.current.get(id).then(nom => {
                if (actif && nom) setNoms(anciens => anciens[id] === nom ? anciens : { ...anciens, [id]: nom })
            })
        }
        return () => { actif = false }
    }, [lecture.data, limite])
    return (
        <section className="vet-section vet-rappels">
            <h2>Rappels de vaccination</h2>
            <label className="filtre">Afficher
                <select value={statut} onChange={e => { setStatut(e.target.value); setLimite(5) }}>
                    <option value="">Tous les rappels</option>
                    <option value="EN_RETARD">En retard</option>
                    <option value="A_RAPPELER">À rappeler</option>
                    <option value="A_JOUR">À jour</option>
                </select>
            </label>
            <Attente lecture={lecture} />
            {lecture.data?.length === 0 && <p>Aucun rappel pour cette sélection.</p>}
            <ul className="vet-liste">
                {lecture.data?.slice(0, limite).map(v => (
                    <li key={v.id} className="vet-entree">
                        <div className="titre-rang">
                            <strong>{noms[v.animalId] || (v.animalId ? 'Animal n° ' + v.animalId : v.vaccin)}</strong>
                            <EtatVaccin statut={v.statut} />
                        </div>
                        <p>{v.animalId && v.vaccin + ' · '}<time dateTime={v.dateRappel}>{dateFr(v.dateRappel)}</time></p>
                        <Link to={'?dossier=' + v.dossierId}>Consulter le dossier n° {v.dossierId}</Link>
                    </li>
                ))}
            </ul>
            {lecture.data?.length > limite && <button className="bouton discret" onClick={() => setLimite(limite + 5)}>Voir plus de rappels</button>}
        </section>
    )
}
