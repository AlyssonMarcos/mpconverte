import { FORMATS } from '../constants'

export function FormatPicker({ format, onChange, disabled }) {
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
