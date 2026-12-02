import { FORMATS, QUALITIES } from '../constants'

export function FormatPicker({ format, quality, onFormatChange, onQualityChange, disabled }) {
  return (
    <div className="picker">
      <fieldset className="picker__formats" disabled={disabled}>
        <legend className="visually-hidden">Formato</legend>
        {FORMATS.map((option) => (
          <label key={option.value} className="picker__format">
            <input
              type="radio"
              name="format"
              value={option.value}
              checked={format === option.value}
              onChange={() => onFormatChange(option.value)}
            />
            <span>{option.label}</span>
          </label>
        ))}
      </fieldset>

      {format === 'MP4' && (
        <label className="picker__quality">
          <span>Qualidade</span>
          <select
            value={quality ?? ''}
            onChange={(event) => onQualityChange(event.target.value ? Number(event.target.value) : null)}
            disabled={disabled}
          >
            {QUALITIES.map((option) => (
              <option key={option.label} value={option.value ?? ''}>
                {option.label}
              </option>
            ))}
          </select>
        </label>
      )}
    </div>
  )
}
