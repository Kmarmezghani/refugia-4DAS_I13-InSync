import { useEffect, useState } from 'react'
import { createPortal } from 'react-dom'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import Maison from '../../components/Maison.jsx'
import Message from '../../components/Message.jsx'
import { ESPECES } from '../ms1-animaux/constantes.js'
import { Attente, dateFr, EtatVaccin, useLecture } from './commun.jsx'
import FormulaireSoin from './FormulaireSoin.jsx'

const sections = {
    consultations: ['Consultations', 'Ajouter une consultation'],
    vaccinations: ['Vaccinations', 'Ajouter une vaccination'],
    treatments: ['Traitements', 'Ajouter un traitement'],
}

const typesSoins = {
    consultations: 'Consultation',
    vaccinations: 'Vaccination',
    treatments: 'Traitement',
}

export default function DossierMedical({ animalId, dossierId, ecriture, admin }) {
    const chemin = animalId ? 'by-animal/' + animalId : dossierId
    const dossier = useLecture('/api/vet/records/' + chemin, Boolean(animalId))
    const id = animalId || dossier.data?.animalId
    const animal = useLecture(id ? '/api/animaux/' + id : null)
    const a = animal.data
    const photo = a?.photos?.find(p => p.principale) ?? a?.photos?.[0]
    const [attente, setAttente] = useState(false)
    const [erreur, setErreur] = useState('')

    async function ouvrir() {
        setAttente(true)
        setErreur('')
        try {
            await api('/api/vet/records', { methode: 'POST', corps: { animalId: a.id } })
            dossier.recharger()
        } catch (e) {
            if (e.status === 409) dossier.recharger()
            else setErreur(e.message)
        } finally {
            setAttente(false)
        }
    }

    return (
        <section className="page vet">
            <Link to="/gestion/veterinaire">← Tous les dossiers</Link>
            <div className="vet-identite">
                {a && <Maison nom={a.nom} photo={photo} />}
                <div>
                    <h1>{a?.nom ?? (id ? 'Animal n° ' + id : 'Dossier médical')}</h1>
                    {a && <p className="note">{[ESPECES[a.espece] ?? a.espece, a.race, 'Animal n° ' + a.id].filter(Boolean).join(' · ')}</p>}
                    {dossier.data && <p>{dossier.data.numeroDossier} · Ouvert le {dateFr(dossier.data.dateOuverture)}</p>}
                </div>
                {a && <Link className="bouton discret" to={'/animaux/' + a.id}>Fiche de l’animal</Link>}
            </div>
            <Attente lecture={animal} />
            <Attente lecture={dossier} />
            {a && dossier.data === null && (
                <Message action={ecriture && <button className="bouton" disabled={attente} onClick={ouvrir}>Ouvrir le dossier</button>}>
                    Cet animal n’a pas encore de dossier médical.
                </Message>
            )}
            {erreur && <Message type="erreur">{erreur}</Message>}
            {dossier.data && <Historique dossier={dossier.data} animal={a} ecriture={ecriture} admin={admin} />}
        </section>
    )
}

function Historique({ dossier, animal, ecriture, admin }) {
    const [section, setSection] = useState('consultations')
    const [edition, setEdition] = useState(null)
    const [notes, setNotes] = useState(dossier.notesGenerales)
    const [succes, setSucces] = useState('')
    const [journalOuvert, setJournalOuvert] = useState(false)
    const historique = useLecture(`/api/vet/records/${dossier.id}/${section}`)
    const journal = useLecture(admin && journalOuvert ? `/api/vet/records/${dossier.id}/annulations` : null)

    function editer(type, element, rubrique) {
        setSucces('')
        setEdition({ type, element, rubrique })
    }

    function enregistrer(resultat) {
        if (edition.type === 'notes') setNotes(resultat.notesGenerales)
        else historique.recharger()
        if (edition.type === 'annulation') journal.recharger()
        setEdition(null)
        setSucces(edition.type === 'annulation' ? 'Entrée annulée.' : 'Modifications enregistrées.')
    }

    return (
        <>
            {!edition && <Impression dossier={dossier} animal={animal} notes={notes} />}
            <section className="vet-notes">
                <div className="titre-rang">
                    <h2>Notes générales</h2>
                    {ecriture && !edition && <button className="lien" onClick={() => editer('notes')}>Modifier les notes</button>}
                </div>
                {edition?.type !== 'notes' && <p>{notes || 'Aucune note pour le moment.'}</p>}
                {edition?.type === 'notes' && <FormulaireSoin edition={edition} dossierId={dossier.id} notes={notes}
                    annuler={() => setEdition(null)} enregistrer={enregistrer} />}
            </section>
            {!ecriture && <p className="note">Vous consultez ce dossier en lecture seule.</p>}
            {succes && <Message type="succes">{succes}</Message>}
            <div className="actions" role="group" aria-label="Historique du dossier">
                {Object.entries(sections).map(([cle, [titre]]) => (
                    <button key={cle} className={cle === section ? 'bouton' : 'bouton discret'} aria-pressed={cle === section}
                            disabled={Boolean(edition)} onClick={() => { setSection(cle); setSucces('') }}>{titre}</button>
                ))}
            </div>
            <div className="titre-rang">
                <h2>{sections[section][0]}</h2>
                {ecriture && !edition && <button className="bouton" onClick={() => editer(section)}>{sections[section][1]}</button>}
            </div>
            {edition && edition.type !== 'notes' && <FormulaireSoin edition={edition} dossierId={dossier.id}
                annuler={() => setEdition(null)} enregistrer={enregistrer} />}
            <Attente lecture={historique} />
            {historique.data && <ListeSoins section={section} soins={historique.data}
                editer={ecriture && !edition ? editer : null}
                annulerSoin={admin && !edition ? soin => editer('annulation', soin, section) : null} />}
            {admin && (
                <details className="vet-notes vet-journal" onToggle={e => setJournalOuvert(e.currentTarget.open)}>
                    <summary>Historique des annulations</summary>
                    <Attente lecture={journal} />
                    {journal.data?.length === 0 && <p>Aucune annulation pour ce dossier.</p>}
                    {journal.data?.length > 0 && (
                        <ul className="vet-liste">
                            {journal.data.map(entree => (
                                <li className="vet-entree" key={entree.type + '-' + entree.soinId}>
                                    <div className="titre-rang">
                                        <h3>{typesSoins[entree.type]} n° {entree.soinId} · {entree.libelle}</h3>
                                        <time dateTime={entree.annuleLe}>
                                            {new Date(entree.annuleLe).toLocaleString('fr-FR', {
                                                dateStyle: 'medium', timeStyle: 'short',
                                            })}
                                        </time>
                                    </div>
                                    <p><strong>Motif</strong> {entree.motif}</p>
                                </li>
                            ))}
                        </ul>
                    )}
                </details>
            )}
        </>
    )
}

function ListeSoins({ section, soins, editer, annulerSoin }) {
    if (!soins.length) return <p className="note">Aucun soin enregistré dans cette rubrique.</p>
    return (
            <ul className="vet-liste">
                {soins.map(soin => (
                    <li className="vet-entree" key={soin.id}>
                        {section === 'consultations' && <>
                            <div className="titre-rang"><h3>{soin.motif}</h3><span>{dateFr(soin.dateConsultation)}</span></div>
                            {soin.diagnostic && <p><strong>Diagnostic</strong> {soin.diagnostic}</p>}
                            <p>{[soin.poids != null && soin.poids + ' kg', soin.temperature != null && soin.temperature + ' °C'].filter(Boolean).join(' · ')}</p>
                            {soin.remarques && <p>{soin.remarques}</p>}
                        </>}
                        {section === 'vaccinations' && <>
                            <div className="titre-rang"><h3>{soin.vaccin}</h3><EtatVaccin statut={soin.statut} /></div>
                            <p>Vaccination le {dateFr(soin.dateVaccination)} · {soin.dateRappel ? 'Rappel le ' + dateFr(soin.dateRappel) : 'Sans rappel'}</p>
                        </>}
                        {section === 'treatments' && <>
                            <div className="titre-rang"><h3>{soin.medicament}</h3><strong>{{ EN_COURS: 'En cours', SUSPENDU: 'Suspendu', TERMINE: 'Terminé' }[soin.statut]}</strong></div>
                            <p>{soin.posologie}</p>
                            <p>Début le {dateFr(soin.dateDebut)}{soin.dateFin && ' · Fin le ' + dateFr(soin.dateFin)}</p>
                        </>}
                        {(editer || annulerSoin) && <div className="actions">
                            {editer && <button className="lien" onClick={() => editer(section, soin)}>Modifier</button>}
                            {editer && section === 'treatments' && soin.statut !== 'TERMINE' &&
                                <button className="lien" onClick={() => editer('statut', soin)}>Changer le statut</button>}
                            {annulerSoin && <button className="lien" onClick={() => annulerSoin(soin)}>Annuler l’entrée</button>}
                        </div>}
                    </li>
                ))}
            </ul>
    )
}

function Impression({ dossier, animal, notes }) {
    const [documentPret, setDocumentPret] = useState(null)
    const [attente, setAttente] = useState(false)
    const [erreur, setErreur] = useState('')

    async function preparer() {
        setAttente(true)
        setErreur('')
        try {
            const historiques = await Promise.all(Object.keys(sections).map(async cle => {
                const soins = await api(`/api/vet/records/${dossier.id}/${cle}`)
                if (!Array.isArray(soins)) throw new Error('Historique incomplet.')
                return [cle, soins]
            }))
            setDocumentPret(historiques)
        } catch (e) {
            setErreur('Impression impossible. ' + e.message)
            setAttente(false)
        }
    }

    useEffect(() => {
        if (!documentPret) return
        function fermer() {
            setDocumentPret(null)
            setAttente(false)
        }
        window.addEventListener('afterprint', fermer)
        window.print()
        return () => window.removeEventListener('afterprint', fermer)
    }, [documentPret])

    return (
        <div>
            <button className="bouton discret" onClick={preparer} disabled={attente}>
                {attente ? 'Préparation du dossier…' : 'Imprimer le dossier / PDF'}
            </button>
            {erreur && <Message type="erreur">{erreur}</Message>}
            {documentPret && createPortal(
                <article className="vet-impression">
                    <p>Refugia · Dossier médical {dossier.numeroDossier}</p>
                    <h1>{animal?.nom ?? 'Animal n° ' + dossier.animalId}</h1>
                    <p>{[ESPECES[animal?.espece] ?? animal?.espece, animal?.race, 'Animal n° ' + dossier.animalId,
                        'Ouvert le ' + dateFr(dossier.dateOuverture)].filter(Boolean).join(' · ')}</p>
                    <h2>Notes générales</h2>
                    <p>{notes || 'Aucune note.'}</p>
                    {documentPret.map(([cle, soins]) => (
                        <section key={cle}>
                            <h2>{sections[cle][0]}</h2>
                            <ListeSoins section={cle} soins={soins} />
                        </section>
                    ))}
                </article>, document.body
            )}
        </div>
    )
}
