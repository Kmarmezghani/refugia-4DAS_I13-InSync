// La petite maison du logo : la photo de l'animal, ou son initiale s'il n'a pas de photo.
import { useState } from 'react'

export default function Maison({ nom, photo }) {
  const [photoCassee, setPhotoCassee] = useState(false)
  const adresse = typeof photo === 'string' ? photo : photo?.url

  return (
    <span className="maison" aria-hidden="true">
      {adresse && !photoCassee
        ? <img src={adresse} alt="" onError={() => setPhotoCassee(true)} />
        : <span>{(nom || '?').charAt(0).toUpperCase()}</span>}
    </span>
  )
}
