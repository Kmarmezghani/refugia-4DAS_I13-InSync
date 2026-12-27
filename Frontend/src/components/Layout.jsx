// Le cadre commun : l'en-tête et le menu. La page affichée remplace <Outlet />.
import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'

const MENU_PUBLIC = [
    { vers: '/animaux', texte: 'Animaux' },
    { vers: '/visites', texte: 'Visites et événements' },
    { vers: '/dons', texte: 'Dons' },
]
const MENU_CLIENT = [
    { vers: '/mes-demandes', texte: 'Mes demandes' },
    { vers: '/mon-profil', texte: 'Mon profil' },
    { vers: '/notifications', texte: 'Notifications' },
    { vers: '/ma-famille', texte: 'Ma famille' },
]
const MENU_PERSONNEL = [
    { vers: '/gestion/demandes', texte: 'Demandes' },
        { vers: '/gestion/dons', texte: 'Dons reçus' },
    { vers: '/gestion/parrainages', texte: 'Parrainages' },
    { vers: '/gestion/statistiques-dons', texte: 'Stats des dons' },
    { vers: '/gestion/familles', texte: 'Familles' },
    { vers: '/gestion/veterinaire', texte: 'Vétérinaire' },
    { vers: '/gestion/utilisateurs', texte: 'Utilisateurs' },
    { vers: '/notifications', texte: 'Notifications' },
    { vers: '/gestion/placements', texte: 'Placements' },
]
const MENU_ADMIN = [
    { vers: '/gestion/statistiques', texte: 'Statistiques' },
]

export default function Layout() {
    const { etat, connecte, utilisateur, aLeRole, seConnecter, seDeconnecter } = useAuth()
    const [menuOuvert, setMenuOuvert] = useState(false)
    const { pathname } = useLocation()

    // Referme le menu du téléphone quand on change de page.
    useEffect(() => setMenuOuvert(false), [pathname])

    let liens = MENU_PUBLIC
    if (connecte) liens = [...MENU_PUBLIC, ...(aLeRole('PERSONNEL') ? MENU_PERSONNEL : MENU_CLIENT)]
    if (connecte && aLeRole('ADMIN')) liens = [...liens, ...MENU_ADMIN]

    return (
        <>
            <a className="passer" href="#contenu">Aller au contenu</a>
            <header className="entete">
                <div className="entete-rang">
                    <Link to="/" className="logo">
                        <img src="/logo.svg" alt="" width="42" height="42" />
                        Refugia
                    </Link>

                    <button className="bouton-menu" aria-expanded={menuOuvert} aria-controls="menu"
                            onClick={() => setMenuOuvert(!menuOuvert)}>
                        {menuOuvert ? 'Fermer' : 'Menu'}
                    </button>

                    <div id="menu" className={menuOuvert ? 'menu ouvert' : 'menu'}>
                        <nav aria-label="Menu principal">
                            {liens.map((lien) => (
                                <NavLink key={lien.vers} to={lien.vers}>{lien.texte}</NavLink>
                            ))}
                        </nav>
                        <div className="compte">
                            {connecte ? (
                                <>
                                    <NavLink className="compte-nom" to="/mon-compte" aria-label={`Mon compte, ${utilisateur.nom}`}>{utilisateur.nom}</NavLink>
                                    <button className="bouton discret" onClick={seDeconnecter}>Se déconnecter</button>
                                </>
                            ) : (
                                <>
                                    <Link to="/inscription">Créer un compte</Link>
                                    <button className="bouton" onClick={() => seConnecter()} disabled={etat !== 'pret'}>Se connecter</button>
                                </>
                            )}
                        </div>
                    </div>
                </div>
            </header>

            {etat === 'erreur' && (
                <p className="bandeau" role="status">
                    La connexion est indisponible : Keycloak ne répond pas, ou le client « refugia-frontend » n'est pas encore créé.
                </p>
            )}

            <main id="contenu" tabIndex={-1}>
                <Outlet />
            </main>
        </>
    )
}