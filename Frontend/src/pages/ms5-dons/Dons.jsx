// Page « Dons et parrainages » du donateur (MS5) : donner, parrainer, payer, suivre ses dons.
import { useState } from 'react'
import { useAuth } from '../../auth/AuthContext.jsx'
import FormulaireDon from './FormulaireDon.jsx'
import FormulaireParrainage from './FormulaireParrainage.jsx'
import MesDons from './MesDons.jsx'
import MesParrainages from './MesParrainages.jsx'
import { useAnimaux } from './outils.js'
import './dons.css'

export default function Dons() {
    const { utilisateur } = useAuth()
    const { animaux, nomAnimal } = useAnimaux()

    // Quand un don ou un parrainage change, on augmente « version » pour recharger les listes.
    const [version, setVersion] = useState(0)
    const apresChangement = () => setVersion((v) => v + 1)

    return (
        <section className="page">
            <div className="titre-rang">
                <h1>Dons et parrainages</h1>
            </div>
            <p className="note">
                Un don aide le refuge à nourrir, soigner et loger les animaux. Un parrainage est un soutien chaque mois pour un animal précis.
            </p>

            <div className="dons-formulaires">
                <FormulaireDon donateurId={utilisateur.id} animaux={animaux} nomAnimal={nomAnimal} apresChangement={apresChangement} />
                <FormulaireParrainage donateurId={utilisateur.id} animaux={animaux} nomAnimal={nomAnimal} apresChangement={apresChangement} />
            </div>

            <MesDons version={version} nomAnimal={nomAnimal} apresChangement={apresChangement} />
            <MesParrainages version={version} nomAnimal={nomAnimal} apresChangement={apresChangement} />
        </section>
    )
}
