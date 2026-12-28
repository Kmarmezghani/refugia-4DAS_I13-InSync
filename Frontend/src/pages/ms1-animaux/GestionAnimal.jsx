// Panneau du personnel sur la fiche d'un animal.
// Chaque bloc appelle un endpoint de MS1 et affiche son message d'erreur (409, 403...).
import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Message from '../../components/Message.jsx'
import { MAX_PHOTOS, STATUTS, TRANSITIONS, dateHeureFr } from './constantes.js'

export default function GestionAnimal({ animal, onChange }) {
    const { aLeRole } = useAuth()
    // version : augmente après chaque action, pour relire la fiche et l'historique.
    const [version, setVersion] = useState(0)
    const apres = () => {
        setVersion((v) => v + 1)
        onChange()
    }

    return (
        <section className="gestion-animal" aria-labelledby="titre-gestion">
            <div className="titre-rang">
                <h2 id="titre-gestion">Gestion (personnel)</h2>
                <Link className="bouton discret" to={`/gestion/animaux/${animal.id}/modifier`}>Modifier les informations</Link>
            </div>
            <BlocStatut animal={animal} apres={apres} />
            <BlocPhotos animal={animal} apres={apres} />
            <BlocFiche animal={animal} version={version} apres={apres} />
            <BlocHistorique animal={animal} version={version} />
            {aLeRole('ADMIN') && <BlocSuppression animal={animal} version={version} />}
        </section>
    )
}

// ---------- statut ----------

function BlocStatut({ animal, apres }) {
    const suivants = TRANSITIONS[animal.statut] ?? []
    const [cible, setCible] = useState('')
    const [motif, setMotif] = useState('')
    const [envoi, setEnvoi] = useState(false)
    const [retour, setRetour] = useState(null)

    async function envoyer(e) {
        e.preventDefault()
        setEnvoi(true)
        setRetour(null)
        try {
            await api(`/api/animaux/${animal.id}/statut`, {
                methode: 'PATCH',
                corps: { nouveauStatut: cible, motif: motif.trim() || null },
            })
            setRetour({ type: 'info', texte: `Statut changé : ${STATUTS[cible]}.` })
            setCible('')
            setMotif('')
            apres()
        } catch (err) {
            setRetour({ type: 'erreur', texte: err.message })
        } finally {
            setEnvoi(false)
        }
    }

    return (
        <div className="bloc">
            <h3>Statut</h3>
            {suivants.length === 0 ? (
                <p>L'animal est adopté : c'est un état final, le statut ne peut plus changer.</p>
            ) : (
                <form className="formulaire en-ligne" onSubmit={envoyer}>
                    <label>
                        Nouveau statut
                        <select value={cible} onChange={(e) => setCible(e.target.value)} required>
                            <option value="">Choisir…</option>
                            {suivants.map((s) => <option key={s} value={s}>{STATUTS[s]}</option>)}
                        </select>
                    </label>
                    <label>
                        Motif (facultatif)
                        <input value={motif} onChange={(e) => setMotif(e.target.value)} maxLength={255} />
                    </label>
                    <button className="bouton" disabled={envoi || !cible}>{envoi ? 'Envoi…' : 'Changer le statut'}</button>
                </form>
            )}
            {retour && <Message type={retour.type}>{retour.texte}</Message>}
        </div>
    )
}

// ---------- photos ----------

const TYPES_ACCEPTES = ['image/jpeg', 'image/png', 'image/webp']
const TAILLE_MAX = 5 * 1024 * 1024

function BlocPhotos({ animal, apres }) {
    const photos = animal.photos ?? []
    const [mode, setMode] = useState('pc')          // 'pc' : depuis l'ordinateur ; 'url' : adresse web
    const [fichier, setFichier] = useState(null)
    const [apercu, setApercu] = useState('')
    const [url, setUrl] = useState('')
    const [principale, setPrincipale] = useState(false)
    const [envoi, setEnvoi] = useState(false)
    const [retour, setRetour] = useState(null)
    const [cleChamp, setCleChamp] = useState(0)     // pour vider le champ fichier après l'envoi
    const complet = photos.length >= MAX_PHOTOS

    // Aperçu de l'image choisie, libéré quand on en choisit une autre.
    useEffect(() => {
        if (!fichier) { setApercu(''); return undefined }
        const adresse = URL.createObjectURL(fichier)
        setApercu(adresse)
        return () => URL.revokeObjectURL(adresse)
    }, [fichier])

    function choisir(e) {
        setRetour(null)
        const f = e.target.files?.[0] ?? null
        if (f && !TYPES_ACCEPTES.includes(f.type)) {
            setRetour({ type: 'erreur', texte: 'Format refusé : choisissez une image JPEG, PNG ou WebP.' })
            setFichier(null)
            return
        }
        if (f && f.size > TAILLE_MAX) {
            setRetour({ type: 'erreur', texte: 'La photo dépasse 5 Mo.' })
            setFichier(null)
            return
        }
        setFichier(f)
    }

    async function ajouter(e) {
        e.preventDefault()
        setEnvoi(true)
        setRetour(null)
        try {
            if (mode === 'pc') {
                const formulaire = new FormData()
                formulaire.append('fichier', fichier)
                formulaire.append('principale', principale)
                await api(`/api/animaux/${animal.id}/photos/fichier`, { methode: 'POST', corps: formulaire })
                setFichier(null)
                setCleChamp((c) => c + 1)
            } else {
                await api(`/api/animaux/${animal.id}/photos`, { methode: 'POST', corps: { url: url.trim(), principale } })
                setUrl('')
            }
            setPrincipale(false)
            setRetour({ type: 'info', texte: 'Photo ajoutée.' })
            apres()
        } catch (err) {
            setRetour({ type: 'erreur', texte: err.message })
        } finally {
            setEnvoi(false)
        }
    }

    async function retirer(photo) {
        if (!window.confirm('Retirer cette photo ?')) return
        setRetour(null)
        try {
            await api(`/api/animaux/${animal.id}/photos/${photo.id}`, { methode: 'DELETE' })
            apres()
        } catch (err) {
            setRetour({ type: 'erreur', texte: err.message })
        }
    }

    return (
        <div className="bloc">
            <h3>Photos ({photos.length} / {MAX_PHOTOS})</h3>
            {photos.length > 0 && (
                <ul className="galerie petite">
                    {photos.map((p) => (
                        <li key={p.id}>
                            <img src={p.url} alt="" />
                            {p.principale && <span className="etiquette">Principale</span>}
                            <button className="bouton discret" onClick={() => retirer(p)}>Retirer</button>
                        </li>
                    ))}
                </ul>
            )}

            {complet ? (
                <p>Le maximum de {MAX_PHOTOS} photos est atteint : retirez-en une pour en ajouter une autre.</p>
            ) : (
                <form className="formulaire" onSubmit={ajouter}>
                    <fieldset className="choix-mode">
                        <legend>Ajouter une photo</legend>
                        <label className="case">
                            <input type="radio" name="mode" checked={mode === 'pc'} onChange={() => setMode('pc')} />
                            Depuis mon ordinateur
                        </label>
                        <label className="case">
                            <input type="radio" name="mode" checked={mode === 'url'} onChange={() => setMode('url')} />
                            Par adresse web
                        </label>
                    </fieldset>

                    {mode === 'pc' ? (
                        <label>
                            Image (JPEG, PNG ou WebP, 5 Mo maximum)
                            <input key={cleChamp} type="file" accept={TYPES_ACCEPTES.join(',')} onChange={choisir} required />
                        </label>
                    ) : (
                        <label>
                            Adresse de la photo
                            <input type="url" value={url} onChange={(e) => setUrl(e.target.value)} placeholder="https://…" required maxLength={500} />
                        </label>
                    )}

                    {mode === 'pc' && apercu && <img className="apercu" src={apercu} alt="Aperçu de la photo choisie" />}

                    <label className="case">
                        <input type="checkbox" checked={principale} onChange={(e) => setPrincipale(e.target.checked)} />
                        Photo principale
                    </label>
                    <button className="bouton" disabled={envoi || (mode === 'pc' && !fichier)}>
                        {envoi ? 'Envoi…' : 'Ajouter la photo'}
                    </button>
                </form>
            )}
            {retour && <Message type={retour.type}>{retour.texte}</Message>}
        </div>
    )
}

// ---------- fiche de présentation ----------

function BlocFiche({ animal, version, apres }) {
    const [fiche, setFiche] = useState(null)
    const [form, setForm] = useState(null)
    const [envoi, setEnvoi] = useState(false)
    const [retour, setRetour] = useState(null)

    useEffect(() => {
        let actif = true
        api(`/api/animaux/${animal.id}/fiche`)
            .then((f) => {
                if (!actif) return
                setFiche(f)
                setForm({
                    description: f.description ?? '',
                    niveauEnergie: f.niveauEnergie,
                    ententeEnfants: f.ententeEnfants,
                    ententeAutresAnimaux: f.ententeAutresAnimaux,
                    besoinsParticuliers: f.besoinsParticuliers ?? '',
                })
            })
            .catch((e) => actif && setRetour({ type: 'erreur', texte: e.message }))
        return () => { actif = false }
    }, [animal.id, version])

    const champ = (nom) => (e) =>
        setForm({ ...form, [nom]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })

    async function enregistrer(e) {
        e.preventDefault()
        setEnvoi(true)
        setRetour(null)
        try {
            await api(`/api/animaux/${animal.id}/fiche`, {
                methode: 'PUT',
                corps: {
                    ...form,
                    niveauEnergie: Number(form.niveauEnergie),
                    description: form.description.trim() || null,
                    besoinsParticuliers: form.besoinsParticuliers.trim() || null,
                },
            })
            setRetour({ type: 'info', texte: 'Fiche enregistrée.' })
            apres()
        } catch (err) {
            setRetour({ type: 'erreur', texte: err.message })
        } finally {
            setEnvoi(false)
        }
    }

    async function changerPublication() {
        setRetour(null)
        try {
            const f = await api(`/api/animaux/${animal.id}/fiche/publication`, {
                methode: 'PATCH',
                corps: { publiee: !fiche.publiee },
            })
            setFiche(f)
            setRetour({ type: 'info', texte: f.publiee ? 'Fiche publiée.' : 'Fiche retirée du catalogue.' })
        } catch (err) {
            // 409 : fiche sans description ou sans photo
            setRetour({ type: 'erreur', texte: err.message })
        }
    }

    if (!form) {
        return (
            <div className="bloc">
                <h3>Fiche de présentation</h3>
                {retour ? <Message type={retour.type}>{retour.texte}</Message> : <p className="chargement">Chargement…</p>}
            </div>
        )
    }

    return (
        <div className="bloc">
            <div className="titre-rang">
                <h3>Fiche de présentation {fiche.publiee ? '(publiée)' : '(non publiée)'}</h3>
                <button className="bouton discret" onClick={changerPublication}>
                    {fiche.publiee ? 'Retirer la publication' : 'Publier la fiche'}
                </button>
            </div>
            <form className="formulaire" onSubmit={enregistrer}>
                <label>
                    Description
                    <textarea rows={4} value={form.description} onChange={champ('description')} maxLength={1000} />
                </label>
                <label>
                    Niveau d'énergie (1 à 5)
                    <input type="number" min={1} max={5} value={form.niveauEnergie} onChange={champ('niveauEnergie')} required />
                </label>
                <label className="case">
                    <input type="checkbox" checked={form.ententeEnfants} onChange={champ('ententeEnfants')} />
                    S'entend avec les enfants
                </label>
                <label className="case">
                    <input type="checkbox" checked={form.ententeAutresAnimaux} onChange={champ('ententeAutresAnimaux')} />
                    S'entend avec les autres animaux
                </label>
                <label>
                    Besoins particuliers
                    <textarea rows={2} value={form.besoinsParticuliers} onChange={champ('besoinsParticuliers')} maxLength={500} />
                </label>
                <button className="bouton" disabled={envoi}>{envoi ? 'Enregistrement…' : 'Enregistrer la fiche'}</button>
            </form>
            {fiche.dateMiseAJour && <p className="discret">Dernière mise à jour : {dateHeureFr(fiche.dateMiseAJour)}</p>}
            {retour && <Message type={retour.type}>{retour.texte}</Message>}
        </div>
    )
}

// ---------- historique ----------

function BlocHistorique({ animal, version }) {
    const [lignes, setLignes] = useState([])
    const [erreur, setErreur] = useState('')

    useEffect(() => {
        let actif = true
        api(`/api/animaux/${animal.id}/historique`)
            .then((h) => actif && setLignes(h ?? []))
            .catch((e) => actif && setErreur(e.message))
        return () => { actif = false }
    }, [animal.id, version])

    return (
        <div className="bloc">
            <h3>Historique des statuts</h3>
            {erreur && <Message type="erreur">{erreur}</Message>}
            {!erreur && (
                <table className="tableau">
                    <thead>
                    <tr><th>Date</th><th>Changement</th><th>Origine</th><th>Motif</th></tr>
                    </thead>
                    <tbody>
                    {lignes.map((l) => (
                        <tr key={l.id}>
                            <td>{dateHeureFr(l.dateChangement)}</td>
                            <td>{l.ancienStatut ? `${STATUTS[l.ancienStatut]} → ` : ''}{STATUTS[l.nouveauStatut]}</td>
                            <td>{l.origine}</td>
                            <td>{l.motif ?? ''}</td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            )}
        </div>
    )
}

// ---------- suppression (ADMIN) ----------

/** Compare deux noms sans tenir compte des majuscules ni des espaces au début et à la fin. */
const memeNom = (a, b) => a.trim().toLocaleLowerCase('fr') === b.trim().toLocaleLowerCase('fr')

function BlocSuppression({ animal, version }) {
    const navigate = useNavigate()
    const dialogue = useRef(null)
    const [supprimable, setSupprimable] = useState(null)   // null : vérification en cours
    const [saisie, setSaisie] = useState('')
    const [touche, setTouche] = useState(false)           // l'utilisateur a commencé à taper
    const [envoi, setEnvoi] = useState(false)
    const [erreur, setErreur] = useState('')

    // Même règle que MS1 (estSupprimable) : seulement si le statut n'a jamais changé
    // (l'historique ne contient que la ligne de création, sans ancien statut).
    useEffect(() => {
        let actif = true
        api(`/api/animaux/${animal.id}/historique`)
            .then((h) => actif && setSupprimable(!(h ?? []).some((l) => l.ancienStatut)))
            .catch(() => actif && setSupprimable(true))       // en cas de doute, MS1 tranchera (409)
        return () => { actif = false }
    }, [animal.id, version])

    const nomCorrect = memeNom(saisie, animal.nom)
    let probleme = ''
    if (touche && !saisie.trim()) probleme = "Tapez le nom de l'animal pour confirmer."
    else if (touche && !nomCorrect) probleme = `Le nom ne correspond pas : tapez « ${animal.nom} ».`

    /** 1re étape : nom correct, on ouvre la fenêtre de confirmation de l'application. */
    function demanderConfirmation(e) {
        e.preventDefault()
        setTouche(true)
        setErreur('')
        if (nomCorrect) dialogue.current?.showModal()
    }

    /** 2e étape : l'administrateur confirme dans la fenêtre. */
    async function confirmer() {
        setEnvoi(true)
        try {
            await api(`/api/animaux/${animal.id}`, { methode: 'DELETE' })
            dialogue.current?.close()
            navigate('/animaux')
        } catch (err) {
            // 403 : pas administrateur ; 409 : la fiche a déjà changé de statut
            dialogue.current?.close()
            setErreur(err.message)
            setEnvoi(false)
        }
    }

    return (
        <div className="bloc danger">
            <h3>Supprimer la fiche (administrateur)</h3>

            {supprimable === null && <p className="chargement">Vérification…</p>}

            {supprimable === false && (
                <p>
                    Suppression impossible : {animal.nom} a déjà changé de statut. La fiche est conservée
                    pour garder son historique (adoptions, accueils, suivi vétérinaire).
                </p>
            )}

            {supprimable && (
                <form className="formulaire" onSubmit={demanderConfirmation} noValidate>
                    <p>
                        Réservé à une fiche saisie par erreur. Cette action est <strong>définitive</strong> :
                        la fiche, ses photos et son historique seront effacés.
                    </p>
                    <label>
                        Pour confirmer, tapez le nom de l'animal : « {animal.nom} »
                        <input
                            value={saisie}
                            onChange={(e) => { setSaisie(e.target.value); setTouche(true) }}
                            autoComplete="off"
                            aria-invalid={Boolean(probleme)}
                            aria-describedby={probleme ? 'erreur-suppression' : undefined}
                            className={probleme ? 'champ-invalide' : undefined}
                        />
                        {probleme && <span id="erreur-suppression" className="erreur-champ" role="alert">{probleme}</span>}
                    </label>
                    <button className="bouton" disabled={envoi || !nomCorrect}>
                        Supprimer {animal.nom}
                    </button>
                </form>
            )}

            {erreur && <Message type="erreur">{erreur}</Message>}

            {/* Fenêtre de confirmation de l'application (remplace window.confirm) ; Échap = Annuler */}
            <dialog
                ref={dialogue}
                className="dialogue"
                aria-labelledby="titre-dialogue"
                aria-describedby="texte-dialogue"
                onCancel={(e) => { if (envoi) e.preventDefault() }}
            >
                <h3 id="titre-dialogue">Supprimer {animal.nom} ?</h3>
                <p id="texte-dialogue">
                    La fiche de <strong>{animal.nom}</strong>, ses photos et son historique seront
                    supprimés définitivement. Cette action ne peut pas être annulée.
                </p>
                <div className="dialogue-actions">
                    <button type="button" className="bouton discret" autoFocus
                            onClick={() => dialogue.current?.close()} disabled={envoi}>
                        Annuler
                    </button>
                    <button type="button" className="bouton bouton-danger" onClick={confirmer} disabled={envoi}>
                        {envoi ? 'Suppression…' : 'Oui, supprimer'}
                    </button>
                </div>
            </dialog>
        </div>
    )
}