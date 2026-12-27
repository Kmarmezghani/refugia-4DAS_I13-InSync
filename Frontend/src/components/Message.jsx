// Affiche une erreur ou une confirmation : <Message type="erreur">...</Message>
export default function Message({ type = 'info', children, action }) {
  return (
    <div className={`message ${type}`} role={type === 'erreur' ? 'alert' : 'status'}>
      <p>{children}</p>
      {action}
    </div>
  )
}
