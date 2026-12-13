export default function Options({ label, values, index, change }: {
  label: string, values: string[], index: number, change: (index: number) => void
}) {
  if (!values.length) return null
  return <div className="product-colors" role="group" aria-label={label}>
    <b>{label}</b>
    {values.map((value, i) => <button key={value} aria-pressed={index === i}
      onClick={() => change(i)}>{value}</button>)}
  </div>
}

