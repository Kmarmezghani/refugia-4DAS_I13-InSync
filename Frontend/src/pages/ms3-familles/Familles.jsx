// Page « Familles d'accueil » (MS3), réservée au PERSONNEL et à l'ADMIN.
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { ESPECES } from '../ms1-animaux/constantes.js'
import Placements from './Placements.jsx'
import './familles.css'

export default function Familles() {
    const [familles, setFamilles] = useState([])
    const [statut, setStatut] = useState('')
    const [espece, setEspece] = useState('')
    const [disponibles, setDisponibles] = useState(false)
    const [page, setPage] = useState(0)
    const [totalPages, setTotalPages] = useState(0)
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)          // +1 = recharger la liste
    const [formulaire, setFormulaire] = useState(null) // null = fermé, {} = création, famille = modification

    const [ouverte, setOuverte] = useState(null) // famille dont on voit les placements

    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')
        const filtres = new URLSearchParams({ page, size: 10, disponibles })
        if (statut) filtres.set('statut', statut)
        if (espece) filtres.set('espece', espece)

        api(`/api/familles?${filtres}`)
            .then((r) => {
                if (!actif) return
                setFamilles(r?.content ?? [])
                setTotalPages(r?.totalPages ?? 0)
            })
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))

        return () => { actif = false }
    }, [statut, espece, disponibles, page, essai])

    // Change un filtre et revient à la première page.
    const filtrer = (changer, valeur) => { changer(valeur); setPage(0) }

    async function changerStatut(famille) {
        const nouveau = famille.statut === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
        try {
            await api(`/api/familles/${famille.id}/statut?statut=${nouveau}`, { methode: 'PATCH' })
            setEssai((n) => n + 1)
        } catch (e) {
            setErreur(e.message)
        }
    }

    return (
        <section className="page">
            <div className="titre-rang">
                <h1>Familles d'accueil</h1>
                <button className="bouton" onClick={() => setFormulaire({})}>Ajouter une famille</button>
            </div>

            {formulaire && (
                <FormulaireFamille
                    key={formulaire.id ?? 'nouvelle'}
                    famille={formulaire}
                    fermer={() => setFormulaire(null)}
                    enregistre={() => { setFormulaire(null); setEssai((n) => n + 1) }}
                />
            )}

            <div className="familles-filtres">
                <label className="filtre">
                    Statut
                    <select value={statut} onChange={(e) => filtrer(setStatut, e.target.value)}>
                        <option value="">Tous</option>
                        <option value="ACTIVE">Active</option>
                        <option value="INACTIVE">Inactive</option>
                    </select>
                </label>
                <label className="filtre">
                    Espèce
                    <select value={espece} onChange={(e) => filtrer(setEspece, e.target.value)}>
                        <option value="">Toutes</option>
                        {Object.entries(ESPECES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
                    </select>
                </label>
                <label className="filtre">
                    <input type="checkbox" checked={disponibles} onChange={(e) => filtrer(setDisponibles, e.target.checked)} />
                    Avec une place libre
                </label>
            </div>

            {chargement && <p className="chargement" role="status">Chargement des familles…</p>}
            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>
                    {erreur}
                </Message>
            )}
            {!chargement && !erreur && familles.length === 0 && <Message>Aucune famille à afficher.</Message>}

            {!chargement && !erreur && (
                <ul className="familles">
                    {familles.map((f) => (
                        <li key={f.id}>
                            <div>
                                <h2>{f.nom}</h2>
                                <p className="note">{[f.email, f.telephone, f.adresse].filter(Boolean).join(' · ')}</p>
                                <p>{(f.especesAcceptees ?? []).map((e) => ESPECES[e] ?? e).join(', ') || 'Aucune espèce'}</p>
                            </div>
                            <div>
                                <span className={`statut ${f.statut}`}>{f.statut === 'ACTIVE' ? 'Active' : 'Inactive'}</span>
                                <p><strong>{f.placesLibres}</strong> place(s) libre(s) sur {f.capacite}</p>
                            </div>
                            <div className="actions">
                                <button className="bouton discret" aria-expanded={ouverte === f.id} onClick={() => setOuverte(ouverte === f.id ? null : f.id)}>
                                    {ouverte === f.id ? 'Fermer' : 'Placements'}
                                </button>
                                <button className="bouton discret" onClick={() => setFormulaire(f)}>Modifier</button>
                                <button className="bouton discret" onClick={() => changerStatut(f)}>
                                    {f.statut === 'ACTIVE' ? 'Désactiver' : 'Activer'}
                                </button>
                            </div>
                            {ouverte === f.id && <Placements famille={f} apresChangement={() => setEssai((n) => n + 1)} />}
                        </li>
                    ))}
                </ul>
            )}

            {totalPages > 1 && (
                <nav className="pagination" aria-label="Pages">
                    <button className="bouton discret" disabled={page === 0} onClick={() => setPage(page - 1)}>Précédente</button>
                    <span>Page {page + 1} sur {totalPages}</span>
                    <button className="bouton discret" disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)}>Suivante</button>
                </nav>
            )}
        </section>
    )
}

// Le même formulaire sert à créer et à modifier.
function FormulaireFamille({ famille, fermer, enregistre }) {
    const [utilisateurs, setUtilisateurs] = useState([])
    const [utilisateurId, setUtilisateurId] = useState(famille.utilisateurId ?? '')
    const [capacite, setCapacite] = useState(famille.capacite ?? 1)
    const [especes, setEspeces] = useState(famille.especesAcceptees ?? [])
    const [erreur, setErreur] = useState('')
    const [envoi, setEnvoi] = useState(false)

    // La liste des comptes actifs vient de MS8 (seulement si la famille n'a pas encore d'utilisateur).
    useEffect(() => {
        if (famille.utilisateurId) return
        api('/api/utilisateurs?statut=ACTIF&size=100')
            .then((r) => setUtilisateurs(r?.content ?? []))
            .catch((e) => setErreur(e.message))
    }, [famille.utilisateurId])

    const cocher = (e) =>
        setEspeces(especes.includes(e) ? especes.filter((x) => x !== e) : [...especes, e])

    async function envoyer(evenement) {
        evenement.preventDefault() // empêche le rechargement de la page
        setEnvoi(true)
        setErreur('')
        try {
            await api(famille.id ? `/api/familles/${famille.id}` : '/api/familles', {
                methode: famille.id ? 'PUT' : 'POST',
                corps: { utilisateurId: Number(utilisateurId), capacite: Number(capacite), especesAcceptees: especes },
            })
            enregistre()
        } catch (e) {
            setErreur(e.message)
            setEnvoi(false)
        }
    }

    return (
        <form className="formulaire" onSubmit={envoyer}>
            <fieldset>
                <legend>{famille.id ? `Modifier ${famille.nom}` : 'Nouvelle famille'}</legend>

                {!famille.utilisateurId && (
                    <label className="champ">
                        Compte de la famille
                        <select required value={utilisateurId} onChange={(e) => setUtilisateurId(e.target.value)}>
                            <option value="">Choisir…</option>
                            {utilisateurs.map((u) => <option key={u.id} value={u.id}>{u.prenom} {u.nom} ({u.email})</option>)}
                        </select>
                    </label>
                )}

                <label className="champ court">
                    Capacité
                    <input type="number" min="1" required value={capacite} onChange={(e) => setCapacite(e.target.value)} />
                </label>

                <div className="choix">
                    {Object.entries(ESPECES).map(([v, t]) => (
                        <label key={v}>
                            <input type="checkbox" checked={especes.includes(v)} onChange={() => cocher(v)} />
                            {t}
                        </label>
                    ))}
                </div>
            </fieldset>

            {erreur && <Message type="erreur">{erreur}</Message>}

            <div className="actions">
                <button className="bouton" disabled={envoi}>{envoi ? 'Enregistrement…' : 'Enregistrer'}</button>
                <button type="button" className="bouton discret" onClick={fermer}>Annuler</button>
            </div>
        </form>
    )
}