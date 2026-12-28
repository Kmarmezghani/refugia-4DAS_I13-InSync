// Page « Utilisateurs » (MS8). Le PERSONNEL consulte, l'ADMIN peut aussi modifier les comptes.
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Message from '../../components/Message.jsx'
import './utilisateurs.css'

// Libellés de tous les types de MS8 (pour afficher correctement un ancien compte).
const TYPES = {
    ADOPTANT: 'Adoptant', FAMILLE_ACCUEIL: "Famille d'accueil", DONATEUR: 'Donateur',
    BENEVOLE: 'Bénévole', PERSONNEL: 'Personnel', ADMIN: 'Administrateur',
}
// Types proposés dans les listes : un par rôle Keycloak (CLIENT, PERSONNEL, ADMIN).
const TYPES_PROPOSES = ['ADOPTANT', 'PERSONNEL', 'ADMIN']

const STATUTS = { ACTIF: 'Actif', SUSPENDU: 'Suspendu', DESACTIVE: 'Désactivé' }
const ACTIONS = {
    CREATION: 'Compte créé', ACTIF: 'Compte réactivé', SUSPENDU: 'Compte suspendu', DESACTIVE: 'Compte désactivé',
    CHANGEMENT_TYPE: 'Type modifié', LIAISON_KEYCLOAK: 'Relié à Keycloak',
}

function dateEnFrancais(date) {
    return date ? new Date(date).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' }) : ''
}

export default function GestionUtilisateurs() {
    const [utilisateurs, setUtilisateurs] = useState([])
    const [type, setType] = useState('')
    const [statut, setStatut] = useState('')
    const [page, setPage] = useState(0)
    const [total, setTotal] = useState({ pages: 0, elements: 0 })
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)

    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')

        // URLSearchParams construit la fin de l'adresse : page=0&size=20&type=ADOPTANT
        const filtres = new URLSearchParams({ page, size: 20 })
        if (type) filtres.set('type', type)
        if (statut) filtres.set('statut', statut)

        api(`/api/utilisateurs?${filtres}`)
            .then((r) => {
                if (!actif) return
                setUtilisateurs(r?.content ?? [])
                setTotal({ pages: r?.totalPages ?? 0, elements: r?.totalElements ?? 0 })
            })
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))

        return () => { actif = false }
    }, [type, statut, page, essai])

    function remplacer(nouveau) {
        setUtilisateurs((liste) => liste.map((u) => (u.id === nouveau.id ? nouveau : u)))
    }

    return (
        <section className="page">
            <div className="titre-rang">
                <h1>Utilisateurs</h1>
                <div className="filtres">
                    <label className="filtre">
                        Type
                        <select value={type} onChange={(e) => { setType(e.target.value); setPage(0) }}>
                            <option value="">Tous</option>
                            {TYPES_PROPOSES.map((v) => <option key={v} value={v}>{TYPES[v]}</option>)}
                        </select>
                    </label>
                    <label className="filtre">
                        Statut
                        <select value={statut} onChange={(e) => { setStatut(e.target.value); setPage(0) }}>
                            <option value="">Tous</option>
                            {Object.entries(STATUTS).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
                        </select>
                    </label>
                </div>
            </div>

            {chargement && <p className="chargement" role="status">Chargement des utilisateurs…</p>}

            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>{erreur}</Message>
            )}

            {!chargement && !erreur && utilisateurs.length === 0 && <Message>Aucun utilisateur ne correspond à ces filtres.</Message>}

            {!chargement && !erreur && utilisateurs.length > 0 && (
                <>
                    <p className="note">{total.elements} {total.elements > 1 ? 'comptes' : 'compte'}</p>
                    <ul className="utilisateurs">
                        {utilisateurs.map((u) => <Utilisateur key={u.id} resume={u} apresChangement={remplacer} />)}
                    </ul>
                    {total.pages > 1 && (
                        <nav className="pagination" aria-label="Pages">
                            <button className="bouton discret" disabled={page === 0} onClick={() => setPage(page - 1)}>Précédente</button>
                            <span>Page {page + 1} sur {total.pages}</span>
                            <button className="bouton discret" disabled={page + 1 >= total.pages} onClick={() => setPage(page + 1)}>Suivante</button>
                        </nav>
                    )}
                </>
            )}
        </section>
    )
}

// Une ligne de la liste. Le détail est chargé seulement à l'ouverture.
function Utilisateur({ resume, apresChangement }) {
    const [ouvert, setOuvert] = useState(false)
    const nom = `${resume.prenom} ${resume.nom}`

    return (
        <li>
            <div className="utilisateur-ligne">
                <div className="utilisateur-nom">
                    <h2>{nom}</h2>
                    <p className="note">{resume.email}</p>
                </div>
                <span>{TYPES[resume.type] ?? resume.type}</span>
                <span className={`etat ${resume.statut}`}>{STATUTS[resume.statut] ?? resume.statut}</span>
                <button className="bouton discret" aria-expanded={ouvert} aria-label={`${ouvert ? 'Fermer' : 'Ouvrir'} le compte de ${nom}`} onClick={() => setOuvert(!ouvert)}>
                    {ouvert ? 'Fermer' : 'Ouvrir'}
                </button>
            </div>
            {ouvert && <Detail id={resume.id} nom={nom} apresChangement={apresChangement} />}
        </li>
    )
}

function Detail({ id, nom, apresChangement }) {
    const { utilisateur: moi, aLeRole } = useAuth()
    const admin = aLeRole('ADMIN')

    const [compte, setCompte] = useState(null)
    const [journal, setJournal] = useState([])
    const [erreur, setErreur] = useState('')
    const [envoi, setEnvoi] = useState(false)
    const [demande, setDemande] = useState('')     // "", "SUSPENDU" ou "DESACTIVE" : attend un motif
    const [motif, setMotif] = useState('')
    const [nouveauType, setNouveauType] = useState('')
    const [info, setInfo] = useState('')

    useEffect(() => {
        let actif = true
        // Le journal est réservé à l'ADMIN : on ne le demande pas pour le PERSONNEL.
        Promise.all([
            api(`/api/utilisateurs/${id}`),
            admin ? api(`/api/utilisateurs/${id}/journal`) : [],
        ])
            .then(([c, j]) => {
                if (!actif) return
                setCompte(c)
                setNouveauType(c.type)
                setJournal([...j].reverse())   // l'action la plus récente en premier
            })
            .catch((e) => actif && setErreur(e.message))
        return () => { actif = false }
    }, [id, admin])

    async function modifier(chemin, corps, texte) {
        setEnvoi(true)
        setErreur('')
        setInfo('')
        try {
            const c = await api(`/api/utilisateurs/${id}/${chemin}`, { methode: 'PATCH', corps })
            setCompte(c)
            setNouveauType(c.type)
            setDemande('')
            setMotif('')
            setInfo(texte)
            apresChangement(c)
            // Si seule la relecture de l'historique échoue, la modification est quand même faite.
            api(`/api/utilisateurs/${id}/journal`).then((j) => setJournal([...j].reverse())).catch(() => {})
        } catch (e) {
            setErreur(e.message)
        } finally {
            setEnvoi(false)
        }
    }

    if (!compte) {
        return erreur
            ? <div className="utilisateur-detail"><Message type="erreur">{erreur}</Message></div>
            : <p className="utilisateur-detail chargement" role="status">Chargement du compte…</p>
    }

    const a = compte.adresse
    const adresse = a && [a.rue, [a.codePostal, a.ville].filter(Boolean).join(' '), a.pays].filter(Boolean).join(', ')
    const cestMoi = compte.keycloakId === moi.id
    const modifiable = admin && !cestMoi && compte.statut !== 'DESACTIVE'
    // Les 3 types proposés, plus le type actuel s'il s'agit d'un ancien type (pour l'afficher correctement).
    const choixTypes = TYPES_PROPOSES.includes(compte.type) ? TYPES_PROPOSES : [compte.type, ...TYPES_PROPOSES]

    return (
        <div className="utilisateur-detail">
            <dl>
                <div><dt>Inscription</dt><dd>{dateEnFrancais(compte.dateInscription)}</dd></div>
                <div><dt>Téléphone</dt><dd>{compte.telephone || 'Non renseigné'}</dd></div>
                <div><dt>Adresse</dt><dd>{adresse || 'Non renseignée'}</dd></div>
                <div><dt>Connexion</dt><dd>{compte.keycloakId ? 'Compte Keycloak relié' : 'Aucun compte Keycloak relié'}</dd></div>
            </dl>

            {admin && cestMoi && <p>C'est votre compte : un autre administrateur doit faire les changements.</p>}
            {admin && !cestMoi && compte.statut === 'DESACTIVE' && <p>Ce compte est désactivé définitivement.</p>}

            {modifiable && demande === '' && (
                <>
                    <form className="changer-type" onSubmit={(e) => { e.preventDefault(); modifier('type', { nouveauType, motif: null }, 'Type modifié.') }}>
                        <label className="filtre">
                            Type
                            <select value={nouveauType} onChange={(e) => setNouveauType(e.target.value)}>
                                {choixTypes.map((v) => <option key={v} value={v}>{TYPES[v] ?? v}</option>)}
                            </select>
                        </label>
                        <button className="bouton discret" disabled={envoi || nouveauType === compte.type}>Changer le type</button>
                    </form>

                    <div className="actions">
                        {compte.statut === 'ACTIF' && <button className="bouton discret" disabled={envoi} onClick={() => setDemande('SUSPENDU')}>Suspendre</button>}
                        {compte.statut === 'SUSPENDU' && <button className="bouton" disabled={envoi} onClick={() => modifier('statut', { nouveauStatut: 'ACTIF', motif: null }, 'Compte réactivé.')}>Réactiver</button>}
                        <button className="bouton discret" disabled={envoi} onClick={() => setDemande('DESACTIVE')}>Désactiver définitivement</button>
                    </div>
                </>
            )}

            {modifiable && demande !== '' && (
                <form className="saisie-motif" onSubmit={(e) => {
                    e.preventDefault()
                    modifier('statut', { nouveauStatut: demande, motif: motif.trim() }, demande === 'SUSPENDU' ? 'Compte suspendu.' : 'Compte désactivé.')
                }}>
                    <p><strong>{demande === 'SUSPENDU'
                        ? `Suspendre le compte de ${nom} ? Vous pourrez le réactiver.`
                        : `Désactiver le compte de ${nom} ? Ce changement est définitif.`}</strong></p>
                    <label>
                        Motif
                        <textarea rows="2" maxLength="255" required autoFocus value={motif} onChange={(e) => setMotif(e.target.value)} />
                    </label>
                    <div className="actions">
                        <button className="bouton danger" disabled={envoi || !motif.trim()}>{demande === 'SUSPENDU' ? 'Suspendre' : 'Désactiver définitivement'}</button>
                        <button type="button" className="bouton discret" disabled={envoi} onClick={() => { setDemande(''); setMotif('') }}>Retour</button>
                    </div>
                </form>
            )}

            {info && <Message type="succes">{info}</Message>}
            {erreur && <Message type="erreur">{erreur}</Message>}

            {admin && journal.length > 0 && (
                <div className="journal">
                    <h3>Historique</h3>
                    <ul>
                        {journal.map((ligne) => (
                            <li key={ligne.id}>
                                <span className="note">{dateEnFrancais(ligne.dateAction)}</span>
                                <span>
                  {ACTIONS[ligne.action] ?? ligne.action}
                                    {ligne.action === 'CHANGEMENT_TYPE' && ligne.detail && ` : ${traduire(ligne.detail)}`}
                                    {ligne.motif && `. Motif : ${ligne.motif}`}
                </span>
                            </li>
                        ))}
                    </ul>
                </div>
            )}
        </div>
    )
}

// "ADOPTANT → PERSONNEL" devient "Adoptant → Personnel"
function traduire(detail) {
    return detail.replace(/[A-Z_]{4,}/g, (mot) => TYPES[mot] ?? mot)
}