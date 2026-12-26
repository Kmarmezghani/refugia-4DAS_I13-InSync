// Fiche d'un animal : publique. Le personnel voit en plus le panneau de gestion.
import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Maison from '../../components/Maison.jsx'
import Message from '../../components/Message.jsx'
import BoutonAdopter from '../ms2-adoptions/BoutonAdopter.jsx'
import GestionAnimal from './GestionAnimal.jsx'
import { ESPECES, SEXES, STATUTS, TAILLES, dateFr } from './constantes.js'
import './animaux.css'

export default function FicheAnimal() {
    const { id } = useParams()
    const { aLeRole } = useAuth()
    const estPersonnel = aLeRole('PERSONNEL') || aLeRole('ADMIN')

    const [animal, setAnimal] = useState(null)
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')

    // Relit l'animal : à l'ouverture, puis après chaque action du personnel.
    const charger = useCallback(() => {
        setErreur('')
        return api(`/api/animaux/${id}`)
            .then(setAnimal)
            .catch((e) => setErreur(e.message))
            .finally(() => setChargement(false))
    }, [id])

    useEffect(() => {
        setChargement(true)
        charger()
    }, [charger])

    if (chargement) return <p className="page chargement" role="status">Chargement de la fiche…</p>

    if (erreur || !animal) {
        return (
            <section className="page">
                <Message type="erreur">{erreur || 'Animal introuvable.'}</Message>
                <p><Link to="/animaux">Retour à la liste des animaux</Link></p>
            </section>
        )
    }

    const photos = animal.photos ?? []
    const principale = photos.find((p) => p.principale) ?? photos[0]

    return (
        <section className="page fiche-animal">
            <p><Link to="/animaux">← Tous les animaux</Link></p>

            <div className="fiche-entete">
                <Maison nom={animal.nom} photo={principale} />
                <div>
                    <h1>{animal.nom}</h1>
                    <p>
                        {[ESPECES[animal.espece], animal.race, SEXES[animal.sexe],
                            TAILLES[animal.taille] && `taille ${TAILLES[animal.taille].toLowerCase()}`]
                            .filter(Boolean).join(' · ')}
                    </p>
                    <span className={`statut ${animal.statut}`}>{STATUTS[animal.statut] ?? animal.statut}</span>
                    <BoutonAdopter animal={animal} />
                </div>
            </div>

            {photos.length > 0 && (
                <ul className="galerie" aria-label={`Photos de ${animal.nom}`}>
                    {photos.map((p) => (
                        <li key={p.id}><img src={p.url} alt={`${animal.nom}${p.principale ? ' (photo principale)' : ''}`} loading="lazy" /></li>
                    ))}
                </ul>
            )}

            <h2>Présentation</h2>
            <p>{animal.description || "La fiche de présentation n'est pas encore rédigée."}</p>

            <dl className="caracteristiques">
                <dt>Énergie</dt><dd>{animal.niveauEnergie} / 5</dd>
                <dt>Avec les enfants</dt><dd>{animal.ententeEnfants ? 'Oui' : 'Non'}</dd>
                <dt>Avec d'autres animaux</dt><dd>{animal.ententeAutresAnimaux ? 'Oui' : 'Non'}</dd>
                {animal.dateNaissance && <><dt>Naissance</dt><dd>{dateFr(animal.dateNaissance)}</dd></>}
                <dt>Arrivée au refuge</dt><dd>{dateFr(animal.dateArrivee)}</dd>
            </dl>

            {estPersonnel && <GestionAnimal animal={animal} onChange={charger} />}
        </section>
    )
}