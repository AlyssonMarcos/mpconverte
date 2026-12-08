import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import '@fontsource-variable/archivo/wdth.css'
import App from './App'
import { FORMATS } from './constants'
import './index.css'

// O resto da página (títulos, textos, perguntas) já vem pronto no HTML; o React monta só a
// ferramenta. data-format diz qual formato a página abre selecionado (ex.: MP3).
const container = document.getElementById('root')
if (!container) throw new Error('Falta o elemento #root na página')
const initialFormat = FORMATS.find((option) => option.value === container.dataset.format)?.value ?? FORMATS[0].value

createRoot(container).render(
  <StrictMode>
    <App initialFormat={initialFormat} />
  </StrictMode>,
)
