// Créer (/gestion/animaux/nouveau) ou modifier (/gestion/animaux/:id/modifier) un animal.
import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../../api/client.js'
import Message from '../../components/Message.jsx'
import { ESPECES, SEXES, TAILLES } from './constantes.js'
import './animaux.css'

const aujourdhui = () => new Date().toISOString().slice(0, 10)

const VIDE = {
    nom: '', espece: 'CHIEN', race: '', sexe: 'MALE', dateNaissance: '', taille: 'MOYEN',
    description: '', niveauEnergie: 3, ententeEnfants: false, ententeAutresAnimaux: false, dateArrivee: aujourdhui(),
}

export default function FormulaireAnimal() {
    const { id } = useParams()
    const modification = Boolean(id)
    const navigate = useNavigate()

    const [form, setForm] = useState(modification ? null : VIDE)
    const [envoi, setEnvoi] = useState(false)
    const [erreur, setErreur] = useState('')

    useEffect(() => {
        if (!modification) return
        api(`/api/animaux/${id}`)
            .then((a) => setForm({
                nom: a.nom, espece: a.espece, race: a.race ?? '', sexe: a.sexe,
                dateNaissance: a.dateNaissance ?? '', taille: a.taille, description: a.description ?? '',
                niveauEnergie: a.niveauEnergie, ententeEnfants: a.ententeEnfants,
                ententeAutresAnimaux: a.ententeAutresAnimaux, dateArrivee: a.dateArrivee ?? '',
            }))
            .catch((e) => setErreur(e.message))
    }, [id, modification])

    const champ = (nom) => (e) =>
        setForm({ ...form, [nom]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })

    async function envoyer(e) {
        e.preventDefault()
        setEnvoi(true)
        setErreur('')
        const corps = {
            ...form,
            nom: form.nom.trim(),
            race: form.race.trim() || null,
            description: form.description.trim() || null,
            dateNaissance: form.dateNaissance || null,
            dateArrivee: form.dateArrivee || null,
            niveauEnergie: Number(form.niveauEnergie),
        }
        try {
            const animal = modification
                ? await api(`/api/animaux/${id}`, { methode: 'PUT', corps })
                : await api('/api/animaux', { methode: 'POST', corps })
            navigate(`/animaux/${animal.id}`)
        } catch (err) {
            setErreur(err.message)   // 400 : liste des champs invalides
            setEnvoi(false)
        }
    }

    if (!form) {
        return (
            <section className="page">
                {erreur ? <Message type="erreur">{erreur}</Message> : <p className="chargement" role="status">Chargement…</p>}
            </section>
        )
    }

    return (
        <section className="page">
            <p><Link to={modification ? `/animaux/${id}` : '/animaux'}>← Retour</Link></p>
            <h1>{modification ? `Modifier ${form.nom}` : 'Nouvel animal'}</h1>

            <form className="formulaire" onSubmit={envoyer}>
                <label>
                    Nom
                    <input value={form.nom} onChange={champ('nom')} required maxLength={60} />
                </label>
                <div className="colonnes">
                    <label>
                        Espèce
                        <select value={form.espece} onChange={champ('espece')}>
                            {Object.entries(ESPECES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
                        </select>
                    </label>
                    <label>
                        Race
                        <input value={form.race} onChange={champ('race')} maxLength={60} />
                    </label>
                </div>
                <div className="colonnes">
                    <label>
                        Sexe
                        <select value={form.sexe} onChange={champ('sexe')}>
                            {Object.entries(SEXES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
                        </select>
                    </label>
                    <label>
                        Taille
                        <select value={form.taille} onChange={champ('taille')}>
                            {Object.entries(TAILLES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
                        </select>
                    </label>
                </div>
                <div className="colonnes">
                    <label>
                        Date de naissance
                        <input type="date" value={form.dateNaissance} onChange={champ('dateNaissance')} max={aujourdhui()} />
                    </label>
                    <label>
                        Date d'arrivée
                        <input type="date" value={form.dateArrivee} onChange={champ('dateArrivee')} max={aujourdhui()} />
                    </label>
                </div>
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

                {erreur && <Message type="erreur">{erreur}</Message>}
                <button className="bouton" disabled={envoi}>
                    {envoi ? 'Enregistrement…' : modification ? 'Enregistrer' : "Créer l'animal"}
                </button>
            </form>
        </section>
    )
}