// Gera o HTML estático de cada página a partir de src/content.ts: <head> (metas, Open Graph,
// JSON-LD) e o conteúdo visível. O React monta só a ferramenta, dentro de #root; o resto da
// página já chega pronto no HTML, para buscadores e prévias de link que não rodam JavaScript.
import { FOOTNOTE, PAGES, RESPONSIBLE_USE } from '../src/content.ts'
import type { ContentBlock, Faq, FormatRow, Page, Platform, Section, Step } from '../src/content.ts'
import { SITE } from './site.ts'

const ESCAPES: Record<string, string> = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }
const esc = (text: string): string => text.replace(/[&<>"]/g, (char) => ESCAPES[char] ?? char)

const slug = (text: string): string =>
  text
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '')

export const pageUrl = (page: Page): string => SITE.url + page.path

// ---------- <head> ----------

function jsonLd(page: Page): string {
  const data = {
    '@context': 'https://schema.org',
    '@graph': [
      {
        '@type': 'WebApplication',
        '@id': `${SITE.url}/#app`,
        name: SITE.name,
        url: `${SITE.url}/`,
        description: PAGES[0].description,
        applicationCategory: 'MultimediaApplication',
        operatingSystem: 'Web',
        browserRequirements: 'Requer JavaScript',
        inLanguage: SITE.language,
      },
      {
        '@type': 'FAQPage',
        url: pageUrl(page),
        inLanguage: SITE.language,
        mainEntity: page.faq.map((item) => ({
          '@type': 'Question',
          name: item.question,
          acceptedAnswer: { '@type': 'Answer', text: item.answer },
        })),
      },
    ],
  }
  // "<" escapado: nenhum texto consegue fechar a tag <script> antes da hora.
  return JSON.stringify(data, null, 2).replace(/</g, '\\u003c')
}

export function renderHead(page: Page): string {
  const url = esc(pageUrl(page))
  const title = esc(page.title)
  const description = esc(page.description)
  return `<meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <meta name="theme-color" content="#16181d" />
    <title>${title}</title>
    <meta name="description" content="${description}" />
    <link rel="canonical" href="${url}" />
    <meta name="robots" content="index, follow" />
    <link rel="icon" type="image/svg+xml" href="/favicon.svg" />
    <meta property="og:type" content="website" />
    <meta property="og:site_name" content="${esc(SITE.name)}" />
    <meta property="og:locale" content="${SITE.locale}" />
    <meta property="og:url" content="${url}" />
    <meta property="og:title" content="${title}" />
    <meta property="og:description" content="${description}" />
    <meta name="twitter:card" content="summary" />
    <meta name="twitter:title" content="${title}" />
    <meta name="twitter:description" content="${description}" />
    <script type="application/ld+json">
${jsonLd(page)}
    </script>`
}

// ---------- Conteúdo visível ----------

function renderSteps(steps: Step[]): string {
  const items = steps
    .map(
      (step, index) => `
          <li class="steps__item">
            <span class="steps__number" aria-hidden="true">${index + 1}</span>
            <h3 class="steps__title">${esc(step.title)}</h3>
            <p class="steps__text">${esc(step.text)}</p>
          </li>`,
    )
    .join('')
  return `<ol class="steps">${items}
        </ol>`
}

function renderTable(rows: FormatRow[]): string {
  const body = rows
    .map(
      (row) => `
              <tr>
                <th scope="row">${esc(row.format)}</th>
                <td data-label="Codificação">${esc(row.codec)}</td>
                <td data-label="Quando usar">${esc(row.use)}</td>
              </tr>`,
    )
    .join('')
  return `<div class="formats">
          <table class="formats__table">
            <thead>
              <tr>
                <th scope="col">Opção</th>
                <th scope="col">Codificação</th>
                <th scope="col">Quando usar</th>
              </tr>
            </thead>
            <tbody>${body}
            </tbody>
          </table>
        </div>`
}

function renderBlock(block: ContentBlock): string {
  if (typeof block === 'string') return `<p class="section__text">${esc(block)}</p>`
  if ('steps' in block) return renderSteps(block.steps)
  if ('table' in block) return renderTable(block.table)
  if ('links' in block) {
    const pages = block.links.map((path) => {
      const target = PAGES.find((other) => other.path === path)
      if (!target) throw new Error(`Link para página que não existe: ${path}`)
      return target
    })
    return `<ul class="related">${relatedItems(pages)}
        </ul>`
  }
  if ('list' in block) {
    const items = block.list.map((item) => `\n          <li>${esc(item)}</li>`).join('')
    return `<ul class="section__list">${items}\n        </ul>`
  }
  throw new Error(`Bloco de conteúdo desconhecido: ${JSON.stringify(block)}`)
}

function renderSection({ title, content }: Section): string {
  const id = `${slug(title)}-title`
  return `
      <section class="section" aria-labelledby="${id}">
        <h2 id="${id}" class="section__title">${esc(title)}</h2>
        ${content.map(renderBlock).join('\n        ')}
      </section>`
}

function renderFaq(faq: Faq[]): string {
  const items = faq
    .map(
      (item) => `
          <details class="faq__item">
            <summary class="faq__question">${esc(item.question)}</summary>
            <p class="faq__answer">${esc(item.answer)}</p>
          </details>`,
    )
    .join('')
  return `
      <section class="section" aria-labelledby="faq-title">
        <h2 id="faq-title" class="section__title">Perguntas frequentes</h2>
        <div class="faq">${items}
        </div>
      </section>`
}

const relatedItems = (pages: Page[]): string =>
  pages
    .map(
      (other) => `
          <li class="related__item">
            <a class="related__link" href="${esc(other.path)}">${esc(other.card.label)}</a>
            <p class="related__text">${esc(other.card.text)}</p>
          </li>`,
    )
    .join('')

function renderRelated(page: Page): string {
  const items = relatedItems(PAGES.filter((other) => other !== page))
  return `
      <nav class="section" aria-labelledby="related-title">
        <h2 id="related-title" class="section__title">Outras formas de usar</h2>
        <ul class="related">${items}
        </ul>
      </nav>`
}

function renderResponsibleUse(): string {
  return `
      <section class="section section--note" aria-labelledby="use-title">
        <h2 id="use-title" class="section__title">Uso responsável</h2>
        <p class="section__text">${esc(RESPONSIBLE_USE)}</p>
      </section>`
}

// Ícones de linha, na cor do texto do site: indicam compatibilidade, não são a marca do site.
const svg = (inner: string): string =>
  `<svg class="platforms__icon" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">${inner}</svg>`

const PLATFORMS: { id: Platform; name: string; icon: string }[] = [
  {
    id: 'youtube',
    name: 'YouTube',
    icon: svg('<rect x="2" y="5" width="20" height="14" rx="4"/><path d="M10 9l5 3-5 3z" fill="currentColor"/>'),
  },
  {
    id: 'facebook',
    name: 'Facebook',
    icon: svg('<path d="M18 2h-3a5 5 0 0 0-5 5v3H7v4h3v8h4v-8h3l1-4h-4V7a1 1 0 0 1 1-1h3z"/>'),
  },
  {
    id: 'instagram',
    name: 'Instagram',
    icon: svg('<rect x="2" y="2" width="20" height="20" rx="5"/><circle cx="12" cy="12" r="4"/><path d="M17.5 6.5h.01"/>'),
  },
]

/** Faixa "Funciona com" na home e nas páginas de plataforma, com link para cada uma. */
function renderPlatforms(page: Page): string {
  if (!page.isBrandHeading && !page.platform) return ''
  const items = PLATFORMS.map((platform) => {
    const target = PAGES.find((other) => other.platform === platform.id)
    if (!target) throw new Error(`Falta a página da plataforma ${platform.id} em src/content.ts`)
    const current = page === target ? ' aria-current="page"' : ''
    return `
            <li><a class="platforms__link" href="${esc(target.path)}"${current}>${platform.icon}${esc(platform.name)}</a></li>`
  }).join('')
  return `
        <nav class="platforms" aria-labelledby="platforms-title">
          <span id="platforms-title" class="platforms__label">Funciona com</span>
          <ul class="platforms__list">${items}
          </ul>
        </nav>`
}

/**
 * Mesma marcação do SearchForm: o campo já aparece antes do JavaScript e, quando o React
 * assume o #root, nada muda de lugar na tela (sem salto de layout).
 */
function renderToolPlaceholder(page: Page): string {
  return `<div id="root" class="tool" data-format="${esc(page.format)}">
      <form class="search">
        <label class="search__label" for="video-url">Link do vídeo</label>
        <div class="search__slot">
          <input id="video-url" class="search__input" type="url" inputmode="url" autocomplete="off" placeholder="https://…" required />
          <button class="button button--primary" type="submit">Buscar vídeo</button>
        </div>
      </form>
      <noscript><p class="alert">Para buscar e baixar vídeos, ative o JavaScript no navegador.</p></noscript>
    </div>`
}

export function renderBody(page: Page): string {
  const home = page.isBrandHeading
    ? ''
    : `<a class="masthead__home" href="/">${esc(SITE.name)}</a>\n        `
  const headingClass = page.isBrandHeading ? 'masthead__brand' : 'masthead__brand masthead__brand--page'
  return `<main class="page">
      <header class="masthead">
        ${home}<h1 class="${headingClass}">${esc(page.heading)}</h1>
        <p class="masthead__lede">${esc(page.lede)}</p>${renderPlatforms(page)}
      </header>

      ${renderToolPlaceholder(page)}

      <div class="info">${page.sections.map(renderSection).join('')}
${renderFaq(page.faq)}
${renderRelated(page)}
${renderResponsibleUse()}
      </div>

      <footer class="footnote">${esc(FOOTNOTE)}</footer>
    </main>`
}
