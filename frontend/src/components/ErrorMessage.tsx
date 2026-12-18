import { errorText } from './errorText'

export function ErrorMessage({ error }: { error: unknown }) {
  if (!error) return null
  return (
    <p className="error" role="alert">
      {errorText(error)}
    </p>
  )
}
