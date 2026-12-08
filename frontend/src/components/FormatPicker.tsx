import { FORMATS } from '../constants'
import type { MediaFormat } from '../types/api'

interface FormatPickerProps {
  format: MediaFormat
  onChange: (format: MediaFormat) => void
  disabled: boolean
}

export function FormatPicker({ format, onChange, disabled }: FormatPickerProps) {
  return (
    <fieldset className="picker" disabled={disabled}>
      <legend className="visually-hidden">Formato</legend>
      {FORMATS.map((option) => (
        <label key={option.value} className="picker__format">
          <input
            type="radio"
            name="format"
            value={option.value}
            checked={format === option.value}
            onChange={() => onChange(option.value)}
          />
          <span>{option.label}</span>
        </label>
      ))}
    </fieldset>
  )
}
