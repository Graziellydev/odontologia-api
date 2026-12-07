import { useEffect, useState } from 'react'

const isoParaBr = (iso) => /^\d{4}-\d{2}-\d{2}$/.test(iso || '')
  ? `${iso.slice(8, 10)}/${iso.slice(5, 7)}/${iso.slice(0, 4)}`
  : ''

function brParaIso(valor) {
  const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(valor.trim())
  if (!match) return null
  const [, dia, mes, ano] = match
  const data = new Date(Number(ano), Number(mes) - 1, Number(dia))
  if (data.getFullYear() !== Number(ano) || data.getMonth() !== Number(mes) - 1 || data.getDate() !== Number(dia)) return null
  return `${ano}-${mes}-${dia}`
}

export default function DataBrInput({ value = '', onChange, min, max, ...props }) {
  const [texto, setTexto] = useState(isoParaBr(value))
  useEffect(() => setTexto(isoParaBr(value)), [value])

  function alterar(event) {
    const proximo = event.target.value
    setTexto(proximo)
    if (!proximo.trim()) {
      event.target.setCustomValidity('')
      onChange?.('')
      return
    }
    const iso = brParaIso(proximo)
    const foraDoIntervalo = iso && ((min && iso < min) || (max && iso > max))
    event.target.setCustomValidity(!iso ? 'Informe uma data válida no formato DD/MM/AAAA.' : foraDoIntervalo ? 'A data está fora do intervalo permitido.' : '')
    if (iso && !foraDoIntervalo) onChange?.(iso)
  }

  return <input {...props} type="text" inputMode="numeric" placeholder="DD/MM/AAAA" value={texto} onChange={alterar} onBlur={(event) => {
    if (!event.target.value.trim()) event.target.setCustomValidity('')
  }} />
}
