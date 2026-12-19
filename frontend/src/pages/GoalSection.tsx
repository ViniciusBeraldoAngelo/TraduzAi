import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'

import { getSettings, updateSettings } from '../api/settings'
import { ErrorMessage } from '../components/ErrorMessage'
import { useI18n } from '../i18n/context'

const MIN_GOAL = 1
const MAX_GOAL = 30

export function GoalSection() {
  const { t } = useI18n()
  const [savedGoal, setSavedGoal] = useState<number | null>(null)
  const [value, setValue] = useState('')
  const [saving, setSaving] = useState(false)
  const [justSaved, setJustSaved] = useState(false)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    getSettings()
      .then((settings) => {
        setSavedGoal(settings.dailyGoal)
        setValue(String(settings.dailyGoal))
      })
      .catch(setError)
  }, [])

  const save = async (event: FormEvent) => {
    event.preventDefault()
    const goal = Number(value)
    if (!Number.isInteger(goal) || goal < MIN_GOAL || goal > MAX_GOAL) {
      setError(new Error(t('settings.goal.invalid')))
      return
    }
    setSaving(true)
    setError(null)
    try {
      const settings = await updateSettings({ dailyGoal: goal })
      setSavedGoal(settings.dailyGoal)
      setJustSaved(true)
    } catch (e) {
      setError(e)
    } finally {
      setSaving(false)
    }
  }

  const unchanged = savedGoal !== null && Number(value) === savedGoal

  return (
    <section className="card">
      <h2>{t('settings.goal.title')}</h2>
      <p className="hint">{t('settings.goal.hint')}</p>
      <form className="goal-form" onSubmit={save} noValidate>
        <label>
          {t('settings.goal.label')}
          <input
            type="number"
            inputMode="numeric"
            min={MIN_GOAL}
            max={MAX_GOAL}
            value={value}
            disabled={savedGoal === null}
            onChange={(e) => {
              setValue(e.target.value)
              setJustSaved(false)
            }}
          />
        </label>
        <button type="submit" className="primary" disabled={saving || savedGoal === null || unchanged}>
          {saving ? t('common.saving') : t('settings.goal.save')}
        </button>
        {justSaved && unchanged && <span className="success">{t('settings.goal.saved')}</span>}
      </form>
      <ErrorMessage error={error} />
    </section>
  )
}
