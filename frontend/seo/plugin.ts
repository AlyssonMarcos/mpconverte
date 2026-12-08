// Plugin do build: cada página de src/content.ts vira um index.html na pasta da sua URL,
// com metas, JSON-LD e conteúdo já no HTML. Também confere sitemap.xml e robots.txt.
import { existsSync, readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import type { Plugin } from 'vite'
import { PAGES } from '../src/content.ts'
import type { Page } from '../src/content.ts'
import { pageUrl, renderBody, renderHead } from './render.ts'
import { SITE } from './site.ts'

const HEAD_MARK = '<!--app-head-->'
const BODY_MARK = '<!--app-body-->'
// Subconjunto latino da fonte principal: o único usado pelos textos em português.
const MAIN_FONT = /archivo-latin-wdth-normal-[\w-]+\.woff2$/

const templatePath = (root: string, page: Page): string => resolve(root, `.${page.path}`, 'index.html')

/** Entradas do build: { home: '/.../index.html', 'converter-youtube-para-mp3': '...' }. */
export function pageInputs(root: string): Record<string, string> {
  return Object.fromEntries(
    PAGES.map((page) => [page.path.replaceAll('/', '') || 'home', templatePath(root, page)]),
  )
}

function checkTemplates(root: string): void {
  for (const page of PAGES) {
    const file = templatePath(root, page)
    if (!existsSync(file)) {
      throw new Error(`Falta ${file} para a página ${page.path}. Copie o index.html de outra página.`)
    }
  }
}

function checkCrawlFiles(root: string): void {
  const sitemap = readFileSync(resolve(root, 'public/sitemap.xml'), 'utf8')
  const listed = [...sitemap.matchAll(/<loc>\s*([^<\s]+)\s*<\/loc>/g)].map((match) => match[1]).sort()
  const expected = PAGES.map(pageUrl).sort()
  if (JSON.stringify(listed) !== JSON.stringify(expected)) {
    throw new Error(
      `public/sitemap.xml não bate com as páginas.\n  No sitemap: ${listed.join(', ')}\n  Esperado:   ${expected.join(', ')}`,
    )
  }
  const robots = readFileSync(resolve(root, 'public/robots.txt'), 'utf8')
  if (!robots.includes(`Sitemap: ${SITE.url}/sitemap.xml`)) {
    throw new Error(`public/robots.txt precisa apontar para ${SITE.url}/sitemap.xml`)
  }
}

export function staticPages(root: string): Plugin[] {
  const pagesByFile = new Map(PAGES.map((page) => [templatePath(root, page), page]))

  return [
    {
      name: 'static-pages',
      buildStart() {
        checkTemplates(root)
        checkCrawlFiles(root)
      },
      transformIndexHtml: {
        order: 'pre',
        handler(html, ctx) {
          const page = pagesByFile.get(resolve(ctx.filename))
          if (!page) throw new Error(`Página sem entrada em src/content.ts: ${ctx.filename}`)
          if (!html.includes(HEAD_MARK) || !html.includes(BODY_MARK)) {
            throw new Error(`${ctx.filename} precisa ter ${HEAD_MARK} e ${BODY_MARK}`)
          }
          return html.replace(HEAD_MARK, renderHead(page)).replace(BODY_MARK, renderBody(page))
        },
      },
    },
    {
      // Pré-carrega a fonte do título para ela chegar antes da primeira pintura (menos troca
      // de fonte e menos salto de layout). Só no build, quando o nome final do arquivo existe.
      name: 'static-pages-font-preload',
      apply: 'build',
      transformIndexHtml: {
        order: 'post',
        handler(html, ctx) {
          const font = Object.keys(ctx.bundle ?? {}).find((file) => MAIN_FONT.test(file))
          if (!font) return html
          return [
            {
              tag: 'link',
              attrs: { rel: 'preload', href: `/${font}`, as: 'font', type: 'font/woff2', crossorigin: '' },
              injectTo: 'head',
            },
          ]
        },
      },
    },
  ]
}
