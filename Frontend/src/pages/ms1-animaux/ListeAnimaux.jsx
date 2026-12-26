// Exemple complet d'une page qui lit des données : à prendre comme modèle.
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import Maison from '../../components/Maison.jsx'
import Message from '../../components/Message.jsx'
import BoutonAdopter from '../ms2-adoptions/BoutonAdopter.jsx'
import { ESPECES, STATUTS } from './constantes.js'

export default function ListeAnimaux() {
    const { aLeRole } = useAuth()
    const estPersonnel = aLeRole('PERSONNEL') || aLeRole('ADMIN')

    // useState : les valeurs que la page retient. Quand elles changent, l'écran se met à jour.
    const [animaux, setAnimaux] = useState([])
    const [espece, setEspece] = useState('')
    const [statut, setStatut] = useState('')
    const [page, setPage] = useState(0)
    const [totalPages, setTotalPages] = useState(0)
    const [chargement, setChargement] = useState(true)
    const [erreur, setErreur] = useState('')
    const [essai, setEssai] = useState(0)

    // useEffect : s'exécute à l'ouverture de la page, puis à chaque changement des filtres, de la page ou de essai.
    useEffect(() => {
        let actif = true
        setChargement(true)
        setErreur('')
        const filtres = (espece ? `&espece=${espece}` : '') + (statut ? `&statut=${statut}` : '')

        api(`/api/animaux?page=${page}&size=12${filtres}`)
            .then((resultat) => {
                if (!actif) return
                setAnimaux(resultat?.content ?? [])
                setTotalPages(resultat?.totalPages ?? 0)
            })
            .catch((e) => actif && setErreur(e.message))
            .finally(() => actif && setChargement(false))

        return () => { actif = false }   // ignore une réponse arrivée trop tard
    }, [espece, statut, page, essai])

    return (
        <section className="page">
            <div className="titre-rang">
                <h1>Les animaux du refuge</h1>
                <label className="filtre">
                    Espèce
                    <select value={espece} onChange={(e) => { setEspece(e.target.value); setPage(0) }}>
                        <option value="">Toutes</option>
                        {Object.entries(ESPECES).map(([valeur, texte]) => <option key={valeur} value={valeur}>{texte}</option>)}
                    </select>
                </label>
                {estPersonnel && (
                    <>
                        <label className="filtre">
                            Statut
                            <select value={statut} onChange={(e) => { setStatut(e.target.value); setPage(0) }}>
                                <option value="">Tous sauf adoptés</option>
                                {Object.entries(STATUTS).map(([valeur, texte]) => <option key={valeur} value={valeur}>{texte}</option>)}
                            </select>
                        </label>
                        <Link className="bouton" to="/gestion/animaux/nouveau">Ajouter un animal</Link>
                    </>
                )}
            </div>

            {chargement && <p className="chargement" role="status">Chargement des animaux…</p>}

            {!chargement && erreur && (
                <Message type="erreur" action={<button className="bouton discret" onClick={() => setEssai(essai + 1)}>Réessayer</button>}>
                    {erreur}
                </Message>
            )}

            {!chargement && !erreur && animaux.length === 0 && (
                <Message>{espece || statut ? 'Aucun animal ne correspond à ces filtres.' : "Aucun animal n'est enregistré pour le moment."}</Message>
            )}

            {!chargement && !erreur && animaux.length > 0 && (
                <>
                    <ul className="animaux">
                        {animaux.map((animal) => (
                            <li key={animal.id}>
                                <Maison nom={animal.nom} photo={animal.photoPrincipale} />
                                <div>
                                    <h2>{animal.nom}</h2>
                                    <p>{[ESPECES[animal.espece] ?? animal.espece, animal.race].filter(Boolean).join(', ')}</p>
                                    <span className={`statut ${animal.statut}`}>{STATUTS[animal.statut] ?? animal.statut}</span>
                                    <Link className="bouton discret" to={`/animaux/${animal.id}`}>Voir la fiche</Link>
                                    <BoutonAdopter animal={animal} />
                                </div>
                            </li>
                        ))}
                    </ul>

                    {totalPages > 1 && (
                        <nav className="pagination" aria-label="Pages">
                            <button className="bouton discret" disabled={page === 0} onClick={() => setPage(page - 1)}>Précédente</button>
                            <span>Page {page + 1} sur {totalPages}</span>
                            <button className="bouton discret" disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)}>Suivante</button>
                        </nav>
                    )}
                </>
            )}
        </section>
    )
}