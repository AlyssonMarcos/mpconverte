const SEGMENTS = 24

interface LevelMeterProps {
  progress: number
  active?: boolean
  label: string
}

/** Barra de progresso em segmentos, como o medidor de nível de um aparelho de som. */
export function LevelMeter({ progress, active, label }: LevelMeterProps) {
  const lit = Math.round((Math.min(Math.max(progress, 0), 100) / 100) * SEGMENTS)

  return (
    <div
      className={`meter${active ? ' meter--active' : ''}`}
      role="progressbar"
      aria-label={label}
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={Math.round(progress)}
    >
      {Array.from({ length: SEGMENTS }, (_, index) => (
        <span key={index} className={`meter__segment${index < lit ? ' meter__segment--lit' : ''}`} />
      ))}
    </div>
  )
}
