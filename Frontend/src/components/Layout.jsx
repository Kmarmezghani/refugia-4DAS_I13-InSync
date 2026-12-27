// Le cadre commun : l'en-tête et le menu. La page affichée remplace <Outlet />.
import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'

const MENU_PUBLIC = [
    { vers: '/animaux', texte: 'Animaux' },
    { vers: '/visites', texte: 'Visites et événements' },
    { vers: '/dons', texte: 'Dons' },
]
// Une fois connecté, tout le monde garde « Notifications » dans la barre.
// Le reste est rangé dans un menu déroulant : « Mon espace » (visiteurs) ou « Gestion » (personnel).
const MENU_CONNECTE = [
    { vers: '/notifications', texte: 'Notifications' },
]
const MENU_CLIENT = [
    { vers: '/mes-demandes', texte: 'Mes demandes' },
    { vers: '/mes-visites', texte: 'Mes visites' },
    { vers: '/mon-profil', texte: 'Mon profil' },
    { vers: '/ma-famille', texte: 'Ma famille' },
]
const MENU_GESTION = [
    { vers: '/gestion/demandes', texte: 'Demandes' },
    { vers: '/gestion/visites', texte: 'Visites' },
    { vers: '/gestion/familles', texte: 'Familles' },
    { vers: '/gestion/placements', texte: 'Placements' },
    { vers: '/gestion/veterinaire', texte: 'Vétérinaire' },
    { vers: '/gestion/dons', texte: 'Dons reçus' },
    { vers: '/gestion/parrainages', texte: 'Parrainages' },
    { vers: '/gestion/statistiques-dons', texte: 'Stats des dons' },
    { vers: '/gestion/utilisateurs', texte: 'Utilisateurs' },
]
const MENU_ADMIN = [
    { vers: '/gestion/statistiques', texte: 'Statistiques' },
]

export default function Layout() {
    const { etat, connecte, utilisateur, aLeRole, seConnecter, seDeconnecter } = useAuth()
    const [menuOuvert, setMenuOuvert] = useState(false)
    const [groupeOuvert, setGroupeOuvert] = useState('')   // titre du menu déroulant ouvert
    const { pathname } = useLocation()

    // Referme le menu du téléphone quand on change de page.
    useEffect(() => { setMenuOuvert(false); setGroupeOuvert('') }, [pathname])

    let liens = MENU_PUBLIC
    const groupes = []   // menus déroulants : { titre, liens }
    if (connecte) {
        liens = [...MENU_PUBLIC, ...MENU_CONNECTE]
        if (aLeRole('PERSONNEL')) groupes.push({ titre: 'Gestion', liens: MENU_GESTION })
        else groupes.push({ titre: 'Mon espace', liens: MENU_CLIENT })
        if (aLeRole('ADMIN')) {
            const gestion = groupes.find((g) => g.titre === 'Gestion')
            if (gestion) gestion.liens = [...gestion.liens, ...MENU_ADMIN]
            else groupes.push({ titre: 'Gestion', liens: MENU_ADMIN })
        }
    }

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
                            {groupes.map((groupe) => (
                                <details key={groupe.titre} className="gestion" open={groupeOuvert === groupe.titre}
                                                                                  onToggle={(e) => {
                                             const estOuvert = e.currentTarget.open   // à lire tout de suite : React le vide ensuite
                                             setGroupeOuvert((actuel) => (estOuvert ? groupe.titre : actuel === groupe.titre ? '' : actuel))
                                         }}>
                                    <summary className={groupe.liens.some((lien) => pathname.startsWith(lien.vers)) ? 'active' : ''}>{groupe.titre}</summary>
                                    <div className="gestion-liste">
                                        {groupe.liens.map((lien) => (
                                            <NavLink key={lien.vers} to={lien.vers}>{lien.texte}</NavLink>
                                        ))}
                                    </div>
                                </details>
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