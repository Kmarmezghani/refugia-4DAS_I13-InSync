// La médaille de collier : la photo de l'animal, ou son initiale s'il n'a pas de photo.
import { useState } from 'react'

export default function Medaille({ nom, photo }) {
  const [photoCassee, setPhotoCassee] = useState(false)
  const adresse = typeof photo === 'string' ? photo : photo?.url

  return (
    <span className="medaille" aria-hidden="true">
      {adresse && !photoCassee
        ? <img src={adresse} alt="" onError={() => setPhotoCassee(true)} />
        : <span>{(nom || '?').charAt(0).toUpperCase()}</span>}
    </span>
  )
}
