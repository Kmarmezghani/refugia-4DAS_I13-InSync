// La liste des pages : une adresse (path) = un composant (element).
// Pour ajouter une page : 1) l'importer, 2) ajouter une ligne <Route>.
import { Routes, Route } from 'react-router-dom'
import Layout from './components/Layout.jsx'
import Protege from './components/Protege.jsx'
import PageAFaire from './components/PageAFaire.jsx'

import Accueil from './pages/commun/Accueil.jsx'
import Introuvable from './pages/commun/Introuvable.jsx'
import ListeAnimaux from './pages/ms1-animaux/ListeAnimaux.jsx'
import FicheAnimal from './pages/ms1-animaux/FicheAnimal.jsx'
import FormulaireAnimal from './pages/ms1-animaux/FormulaireAnimal.jsx'
import Statistiques from './pages/ms1-animaux/Statistiques.jsx'
import MesDemandes from './pages/ms2-adoptions/MesDemandes.jsx'
import MonProfil from './pages/ms2-adoptions/MonProfil.jsx'
import GestionDemandes from './pages/ms2-adoptions/GestionDemandes.jsx'
import MesNotifications from './pages/ms7-notifications/MesNotifications.jsx'
import Inscription from './pages/ms8-utilisateurs/Inscription.jsx'
import MonCompte from './pages/ms8-utilisateurs/MonCompte.jsx'
import GestionUtilisateurs from './pages/ms8-utilisateurs/GestionUtilisateurs.jsx'
import Dons from './pages/ms5-dons/Dons.jsx'
import GestionDons from './pages/ms5-dons/GestionDons.jsx'
import GestionParrainages from './pages/ms5-dons/GestionParrainages.jsx'
import StatistiquesDons from './pages/ms5-dons/StatistiquesDons.jsx'
import Familles from './pages/ms3-familles/Familles.jsx'
import MaFamille from './pages/ms3-familles/MaFamille.jsx'
import GestionPlacements from './pages/ms3-familles/GestionPlacements.jsx'
import Visites from './pages/ms6-visites/Visites.jsx'
import MesVisites from './pages/ms6-visites/MesVisites.jsx'
import GestionVisites from './pages/ms6-visites/GestionVisites.jsx'


export default function App() {
    return (
        <Routes>
            <Route element={<Layout />}>
                <Route path="/" element={<Accueil />} />

                {/* MS1 Animaux */}
                <Route path="/animaux" element={<ListeAnimaux />} />
                <Route path="/animaux/:id" element={<FicheAnimal />} />
                <Route path="/gestion/animaux/nouveau" element={<Protege role="PERSONNEL"><FormulaireAnimal /></Protege>} />
                <Route path="/gestion/animaux/:id/modifier" element={<Protege role="PERSONNEL"><FormulaireAnimal /></Protege>} />
                <Route path="/gestion/statistiques" element={<Protege role="ADMIN"><Statistiques /></Protege>} />

                {/* MS2 Demandes d'adoption */}
                <Route path="/mes-demandes" element={<Protege role="CLIENT"><MesDemandes /></Protege>} />
                <Route path="/mon-profil" element={<Protege role="CLIENT"><MonProfil /></Protege>} />
                <Route path="/gestion/demandes" element={<Protege role="PERSONNEL"><GestionDemandes /></Protege>} />

                {/* MS3 Familles d'accueil */}
                <Route path="/ma-famille" element={<Protege role="CLIENT"><MaFamille /></Protege>} />
                <Route path="/gestion/familles" element={<Protege role="PERSONNEL"><Familles /></Protege>} />
                <Route path="/gestion/placements" element={<Protege role="PERSONNEL"><GestionPlacements /></Protege>} />

                {/* MS7 Notifications */}
                <Route path="/notifications" element={<Protege><MesNotifications /></Protege>} />

                {/* MS8 Utilisateurs */}
                <Route path="/inscription" element={<Inscription />} />
                <Route path="/mon-compte" element={<Protege><MonCompte /></Protege>} />
                <Route path="/gestion/utilisateurs" element={<Protege role="PERSONNEL"><GestionUtilisateurs /></Protege>} />

                {/* Pages des autres services : remplacer <PageAFaire /> par la vraie page */}
                <Route path="/gestion/veterinaire" element={<Protege role="PERSONNEL"><PageAFaire titre="Suivi vétérinaire" service="MS4" dossier="ms4-veterinaire" /></Protege>} />
                {/* MS5 Dons et parrainages */}
                <Route path="/dons" element={<Protege><Dons /></Protege>} />
                <Route path="/gestion/dons" element={<Protege role="PERSONNEL"><GestionDons /></Protege>} />
                <Route path="/gestion/parrainages" element={<Protege role="PERSONNEL"><GestionParrainages /></Protege>} />
                <Route path="/gestion/statistiques-dons" element={<Protege role="PERSONNEL"><StatistiquesDons /></Protege>} />
                {/* MS6 Visites et événements */}
                <Route path="/visites" element={<Visites />} />
                <Route path="/mes-visites" element={<Protege role="CLIENT"><MesVisites /></Protege>} />
                <Route path="/gestion/visites" element={<Protege role="PERSONNEL"><GestionVisites /></Protege>} />

                <Route path="*" element={<Introuvable />} />
            </Route>
        </Routes>
    )
}