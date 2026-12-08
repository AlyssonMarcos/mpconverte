// Textos de todas as páginas do site. O build (frontend/seo/) gera, a partir daqui, o HTML
// estático de cada página: metas, conteúdo visível e JSON-LD. Assim as perguntas frequentes
// visíveis e as do JSON-LD saem sempre iguais.
//
// Mantenha em sincronia com a configuração do servidor. Por decisão do dono, os limites
// FILE_TTL, MAX_VIDEO_DURATION e MAX_FILE_SIZE não são citados no site (nem duração máxima,
// nem tamanho máximo, nem quanto tempo o arquivo fica no servidor). O limite de tentativas
// do nginx (10 buscas/downloads por minuto) continua citado no FAQ.
//
// Formato das seções: { title, content: [...] }. Cada item de content é um parágrafo (texto)
// ou um bloco: { list: [textos] }, { steps: [{ title, text }] }, { table: [{ format, codec, use }] }
// ou { links: [paths] } (links para outras páginas, com o card de cada uma).
//
// Página nova: acrescente em PAGES, crie a pasta com o index.html (copie de uma página
// existente) e inclua a URL em public/sitemap.xml. O build avisa se faltar alguma coisa.
import type { MediaFormat } from './types/api'

export interface Step {
  title: string
  text: string
}

export interface FormatRow {
  format: string
  codec: string
  use: string
}

export interface Faq {
  question: string
  answer: string
}

/** Parágrafo (texto) ou bloco; ver "Formato das seções" acima. */
export type ContentBlock =
  | string
  | { list: string[] }
  | { steps: Step[] }
  | { table: FormatRow[] }
  | { links: string[] }

export interface Section {
  title: string
  content: ContentBlock[]
}

export type Platform = 'youtube' | 'facebook' | 'instagram'

export interface Page {
  path: string
  platform?: Platform
  title: string
  description: string
  heading: string
  isBrandHeading?: boolean
  lede: string
  format: MediaFormat
  card: { label: string; text: string }
  sections: Section[]
  faq: Faq[]
}

export const STEPS: Step[] = [
  {
    title: 'Cole o link',
    text: 'Copie o endereço do vídeo no YouTube, no Facebook ou no Instagram, pelo navegador ou pelo botão Compartilhar do app, e cole no campo acima.',
  },
  {
    title: 'Escolha o formato',
    text: 'Em Vídeo MP4 aparecem todas as qualidades que o vídeo tem, com o tamanho de cada uma. Em Áudio MP3 você leva só o som.',
  },
  {
    title: 'Baixe o arquivo',
    text: 'Clique em Baixar na qualidade que quiser. Quando terminar, o arquivo vai para a pasta de downloads do seu navegador.',
  },
]

export const FORMAT_GUIDE: FormatRow[] = [
  {
    format: 'Vídeo MP4 até 1080p',
    codec: 'H.264',
    use: 'Toca em qualquer celular, computador ou TV. A melhor escolha para a maioria dos casos.',
  },
  {
    format: 'Vídeo MP4 em 1440p e 4K',
    codec: 'AV1',
    use: 'Imagem mais nítida e arquivo bem maior. Aparelhos antigos podem não reproduzir.',
  },
  {
    format: 'Áudio MP3',
    codec: 'MP3, melhor qualidade disponível',
    use: 'Para músicas, podcasts, aulas e entrevistas.',
  },
]

// Perguntas usadas em mais de uma página: o mesmo texto em todas.
const QUALITIES_MISSING: Faq = {
  question: 'Por que algumas qualidades não aparecem?',
  answer:
    'A lista mostra só o que o YouTube oferece para aquele vídeo. Vídeos antigos ou enviados em baixa resolução têm menos opções.',
}

const AV1_NOT_PLAYING: Faq = {
  question: 'Baixei em 1440p ou 4K e o vídeo não abre. O que fazer?',
  answer:
    'Nessas resoluções o YouTube só entrega vídeo em AV1. No Windows, instale a Extensão de Vídeo AV1, gratuita na Microsoft Store, ou use um player como o VLC. Se preferir não instalar nada, baixe em 1080p, que toca em qualquer aparelho.',
}

const SIZE_ESTIMATE: Faq = {
  question: 'O tamanho mostrado é exato?',
  answer: 'É uma estimativa informada pelo YouTube. O arquivo final costuma ficar bem próximo do valor da lista.',
}

export const FAQ: Faq[] = [
  {
    question: 'De quais sites dá para baixar?',
    answer:
      'Do YouTube (vídeos e Shorts), do Facebook e do Instagram (vídeos e Reels públicos). Stories, publicações privadas e qualquer conteúdo que só abre com login não podem ser baixados. No Instagram, algumas publicações não abrem sem login e alguns Reels vêm sem som.',
  },
  QUALITIES_MISSING,
  AV1_NOT_PLAYING,
  SIZE_ESTIMATE,
  {
    question: 'Posso baixar uma playlist ou um canal inteiro?',
    answer: 'Não. Se você colar o link de uma playlist ou de um canal, só o primeiro vídeo é usado.',
  },
  {
    question: 'Funciona com Shorts?',
    answer:
      'Sim. Como os Shorts são verticais, a qualidade aparece pelo lado menor da imagem: um vídeo de 1080 × 1920 aparece como 1080p.',
  },
  {
    question: 'Por que o download falhou?',
    answer:
      'Vídeos privados, com restrição de idade, ao vivo, que só abrem com login ou bloqueados na região do servidor não podem ser baixados. Confira se o vídeo abre normalmente sem login e tente de novo.',
  },
  {
    question: 'Apareceu "Muitos downloads em andamento" ou "Muitas tentativas seguidas". E agora?',
    answer:
      'Para continuar rápido para todo mundo, o servidor processa poucos downloads ao mesmo tempo e aceita até 10 buscas ou downloads por minuto de cada pessoa. Espere um minuto e tente de novo.',
  },
]

export const RESPONSIBLE_USE =
  'Baixe vídeos que são seus, que têm licença livre (como Creative Commons) ou que o autor autorizou. ' +
  'Baixar conteúdo protegido sem permissão pode violar direitos autorais e os termos de uso do ' +
  'YouTube, do Facebook e do Instagram. O MP Converte não guarda os arquivos: cada um é apagado do servidor pouco depois do download.'

export const FOOTNOTE =
  'O MP Converte não tem ligação com o YouTube, o Google, o Facebook, o Instagram nem a Meta.'

/**
 * Uma entrada por página. path = URL (com barra no fim) e pasta do index.html.
 * title até ~60 caracteres, description até ~155. format = formato que a ferramenta já
 * mostra selecionado depois da busca. card = como a página aparece em "Outras formas de usar".
 * platform = página de uma plataforma (youtube, facebook, instagram): ela e a home mostram a
 * faixa "Funciona com" com os ícones (ver PLATFORMS em seo/render.ts).
 */
export const PAGES: [Page, ...Page[]] = [
  {
    path: '/',
    title: 'MP Converte: baixar vídeo do YouTube em MP4 ou MP3',
    description:
      'Baixe vídeos do YouTube em MP4, até 4K quando o vídeo tiver, ou só o áudio em MP3. Também baixa vídeos e Reels públicos do Facebook e do Instagram.',
    heading: 'MP Converte',
    isBrandHeading: true,
    lede: 'Cole um link do YouTube, do Facebook ou do Instagram e baixe o vídeo em MP4. Do YouTube e do Facebook, também dá para levar só o áudio em MP3.',
    format: 'MP4',
    card: {
      label: 'Página inicial',
      text: 'Vídeo em MP4 ou áudio em MP3, com o guia de formatos e todas as perguntas frequentes.',
    },
    sections: [
      { title: 'Como funciona', content: [{ steps: STEPS }] },
      { title: 'Formatos e qualidades', content: [{ table: FORMAT_GUIDE }] },
    ],
    faq: FAQ,
  },
  {
    path: '/youtube/',
    platform: 'youtube',
    title: 'Baixar do YouTube: MP4, MP3, Shorts e 4K | MP Converte',
    description:
      'Tudo para baixar do YouTube: vídeo em MP4 até 4K quando o vídeo tiver, áudio em MP3 e Shorts verticais. Veja o tamanho de cada qualidade antes de baixar.',
    heading: 'Baixar vídeos do YouTube',
    lede: 'Vídeos, Shorts e áudio do YouTube num lugar só. Cole o link, veja as qualidades que o vídeo tem e baixe em MP4 ou só o áudio em MP3.',
    format: 'MP4',
    card: {
      label: 'Baixar do YouTube',
      text: 'Vídeos e Shorts em MP4, até 4K quando o vídeo tiver, ou só o áudio em MP3.',
    },
    sections: [
      {
        title: 'O que dá para baixar do YouTube',
        content: [
          'Com um link do YouTube você escolhe entre o vídeo em MP4, com imagem e som no mesmo arquivo, e só o áudio em MP3. Cada página abaixo explica um caso em detalhe:',
          {
            links: [
              '/baixar-video-youtube-mp4/',
              '/converter-youtube-para-mp3/',
              '/baixar-shorts-youtube/',
              '/baixar-video-youtube-1080p-4k/',
            ],
          },
        ],
      },
      {
        title: 'Links do YouTube que funcionam',
        content: [
          {
            list: [
              'Vídeos: youtube.com/watch?v=… e youtu.be/…',
              'Shorts: youtube.com/shorts/…',
              'Links copiados pelo botão Compartilhar do app, no celular.',
              'Playlists e canais: só o primeiro vídeo é usado.',
              'Transmissões ao vivo: só depois que terminam.',
            ],
          },
        ],
      },
      {
        title: 'Quando o vídeo não pode ser baixado',
        content: [
          'O MP Converte não pede login. Vídeos privados, com restrição de idade, que só abrem com login ou bloqueados na região do servidor não podem ser baixados.',
        ],
      },
    ],
    faq: [
      {
        question: 'Preciso instalar algum aplicativo?',
        answer:
          'Não. O MP Converte funciona no navegador do celular ou do computador. Cole o link, escolha o formato e o arquivo vai para a pasta de downloads do navegador.',
      },
      {
        question: 'Qual a maior qualidade que dá para baixar?',
        answer:
          'A maior que aparece na lista para aquele vídeo, como 4K quando ele tiver. Até 1080p o vídeo vem em H.264, que toca em qualquer aparelho; acima disso, em AV1.',
      },
      QUALITIES_MISSING,
      {
        question: 'Posso baixar uma playlist inteira?',
        answer: 'Não. Se você colar o link de uma playlist ou de um canal, só o primeiro vídeo é usado.',
      },
    ],
  },
  {
    path: '/converter-youtube-para-mp3/',
    title: 'Converter vídeo do YouTube para MP3 | MP Converte',
    description:
      'Extraia o áudio de vídeos do YouTube em MP3, na melhor qualidade disponível. Bom para aulas, podcasts e entrevistas em qualquer lugar.',
    heading: 'Converter vídeo do YouTube para MP3',
    lede: 'Cole o link e leve só o áudio, em MP3, para ouvir aulas, podcasts e entrevistas em qualquer lugar.',
    format: 'MP3',
    card: {
      label: 'Converter para MP3',
      text: 'Só o áudio, para ouvir aulas, podcasts e entrevistas sem a tela ligada.',
    },
    sections: [
      {
        title: 'Como converter para MP3',
        content: [
          {
            steps: [
              {
                title: 'Cole o link',
                text: 'Copie o endereço do vídeo no navegador ou pelo botão Compartilhar do app e cole no campo acima.',
              },
              {
                title: 'Busque o vídeo',
                text: 'Toque em Buscar vídeo. Nesta página, a opção Áudio MP3 já vem selecionada.',
              },
              {
                title: 'Baixe o MP3',
                text: 'Clique em Baixar. O áudio é baixado, convertido e salvo na pasta de downloads do navegador.',
              },
            ],
          },
        ],
      },
      {
        title: 'Qualidade do áudio',
        content: [
          'O MP3 é gerado a partir da melhor faixa de áudio que o YouTube oferece para o vídeo, com a configuração de maior qualidade da conversão. Ele não fica melhor que o original: se o vídeo foi gravado com som baixo ou abafado, o MP3 vai soar igual.',
          'MP3 toca em qualquer celular, computador, som de carro e caixa de som, sem precisar de aplicativo especial.',
        ],
      },
      {
        title: 'Para que usar o áudio em MP3',
        content: [
          {
            list: [
              'Ouvir aulas e palestras com a tela desligada, gastando menos bateria e menos espaço que o vídeo.',
              'Levar podcasts e entrevistas para ouvir sem internet, no ônibus, no carro ou no avião.',
              'Guardar o áudio de vídeos que você mesmo publicou, como uma apresentação ou uma live encerrada.',
              'Ouvir músicas com licença livre ou que o autor liberou para download.',
            ],
          },
        ],
      },
      {
        title: 'Quanto tempo demora',
        content: [
          'São duas etapas, e as duas aparecem na barra de andamento: primeiro "Baixando", depois "Convertendo para MP3". Quanto mais longo o vídeo, mais tempo leva: um vídeo curto fica pronto rápido, uma aula longa demora mais.',
          'Transmissões ao vivo só podem ser convertidas depois que terminam.',
        ],
      },
    ],
    faq: [
      {
        question: 'Com qual qualidade o MP3 é gerado?',
        answer:
          'Com a melhor qualidade disponível. O áudio sai da melhor faixa que o YouTube oferece para aquele vídeo e é convertido com a configuração de maior qualidade. Ele não fica melhor que o som original do vídeo.',
      },
      {
        question: 'Posso converter uma playlist inteira para MP3?',
        answer:
          'Não. Se você colar o link de uma playlist ou de um canal, só o primeiro vídeo é usado. Para converter outros, cole o link de cada vídeo.',
      },
      {
        question: 'Onde o MP3 fica salvo?',
        answer:
          'Na pasta de downloads do seu navegador. Logo depois do download, você ainda pode usar "Baixar o arquivo de novo". Pouco tempo depois, o arquivo é apagado do servidor.',
      },
    ],
  },
  {
    path: '/baixar-video-youtube-mp4/',
    title: 'Baixar vídeo do YouTube em MP4 | MP Converte',
    description:
      'Baixe vídeos do YouTube em MP4, com imagem e som no mesmo arquivo. Escolha a qualidade vendo o tamanho de cada uma. No celular ou no computador.',
    heading: 'Baixar vídeo do YouTube em MP4',
    lede: 'MP4 abre em praticamente qualquer aparelho. Cole o link, escolha a qualidade e salve o vídeo com imagem e som no mesmo arquivo.',
    format: 'MP4',
    card: {
      label: 'Baixar em MP4',
      text: 'Imagem e som no mesmo arquivo, no formato que abre em qualquer aparelho.',
    },
    sections: [
      {
        title: 'Por que baixar em MP4',
        content: [
          'O MP4 abre no player do celular, do computador e da maioria das TVs, sem conversão. Até 1080p, o vídeo vem em H.264, a codificação mais compatível, e o áudio já vem junto no mesmo arquivo.',
          'O arquivo é salvo com o título do vídeo no nome, então fica fácil de achar depois.',
        ],
      },
      {
        title: 'Como escolher a qualidade',
        content: [
          'Depois da busca aparece a lista de qualidades que o vídeo tem, da maior para a menor, com o tamanho aproximado de cada uma. Uma referência rápida:',
          {
            list: [
              '360p e menores: para economizar espaço e dados.',
              '720p (HD): boa para assistir no celular, ocupando pouco espaço.',
              '1080p (Full HD): boa para computador e TV, e toca em qualquer aparelho.',
              '1440p e 4K: mais nitidez e arquivos bem maiores, em AV1, que aparelhos antigos podem não reproduzir.',
            ],
          },
        ],
      },
      {
        title: 'No celular e no computador',
        content: [
          'O MP Converte funciona no navegador, sem instalar aplicativo. No celular, copie o link pelo botão Compartilhar do app do YouTube, cole no campo acima e toque em Buscar vídeo.',
          'Quando o download termina, o arquivo vai para a pasta de downloads do navegador. No iPhone, ele aparece no app Arquivos.',
        ],
      },
    ],
    faq: [
      {
        question: 'O vídeo em MP4 vem com som?',
        answer:
          'Sim. Imagem e áudio são juntados no mesmo arquivo MP4 antes do download. Na barra de andamento, essa etapa aparece como "Juntando vídeo e áudio".',
      },
      {
        question: 'Qual qualidade escolher para assistir no celular?',
        answer:
          '720p ou 1080p. Elas vêm em H.264, que toca em qualquer celular, e ocupam bem menos espaço que 1440p ou 4K. O tamanho de cada opção aparece na lista antes de baixar.',
      },
      QUALITIES_MISSING,
      SIZE_ESTIMATE,
    ],
  },
  {
    path: '/baixar-shorts-youtube/',
    title: 'Baixar Shorts do YouTube em MP4 ou MP3 | MP Converte',
    description:
      'Cole o link de um Short do YouTube e baixe o vídeo vertical em MP4 ou só o áudio em MP3. Funciona no navegador do celular, sem instalar aplicativo.',
    heading: 'Baixar Shorts do YouTube',
    lede: 'Cole o link de um Short e salve o vídeo vertical em MP4, ou só o áudio em MP3, direto pelo navegador do celular ou do computador.',
    format: 'MP4',
    card: {
      label: 'Baixar Shorts',
      text: 'Vídeos verticais em MP4, ou só o áudio em MP3.',
    },
    sections: [
      {
        title: 'Como copiar o link de um Short',
        content: [
          {
            steps: [
              {
                title: 'Abra o Short',
                text: 'No app do YouTube, abra o Short que você quer baixar e toque em Compartilhar.',
              },
              {
                title: 'Copie o link',
                text: 'Escolha Copiar link. O endereço costuma ter o formato youtube.com/shorts/…',
              },
              {
                title: 'Cole e baixe',
                text: 'Cole no campo acima, toque em Buscar vídeo e escolha a qualidade ou o áudio em MP3.',
              },
            ],
          },
        ],
      },
      {
        title: 'Vídeo vertical e a qualidade 1080p',
        content: [
          'Os Shorts são gravados em pé, na proporção 9:16. Por isso, a lista de qualidades usa o lado menor da imagem: um Short de 1080 × 1920 aparece como 1080p, igual a um vídeo deitado em Full HD.',
          'O arquivo baixado continua vertical, do jeito que foi publicado. Até 1080p, o vídeo vem em H.264 e toca em qualquer celular.',
        ],
      },
      {
        title: 'Só o áudio de um Short',
        content: [
          'Quer só o som, como uma fala ou uma dica? Depois da busca, escolha Áudio MP3. Como os Shorts são curtos, o arquivo é pequeno e o download costuma terminar rápido.',
        ],
      },
    ],
    faq: [
      {
        question: 'Por que um Short aparece como 1080p e não como 1920p?',
        answer:
          'Porque a lista usa o lado menor da imagem. Um Short de 1080 × 1920 tem a mesma nitidez de um vídeo deitado em 1080p, então aparece como 1080p.',
      },
      {
        question: 'O Short baixado fica deitado?',
        answer: 'Não. O arquivo MP4 mantém a orientação vertical em que o Short foi publicado.',
      },
      {
        question: 'Funciona com o link copiado pelo app do celular?',
        answer:
          'Sim. Links como youtube.com/shorts/…, youtu.be/… e youtube.com/watch?v=… funcionam. Cole o link do jeito que o app copiar.',
      },
      {
        question: 'Posso baixar todos os Shorts de um canal de uma vez?',
        answer:
          'Não. Se você colar o link de um canal ou de uma playlist, só o primeiro vídeo é usado. Cole o link de cada Short que quiser baixar.',
      },
    ],
  },
  {
    path: '/baixar-video-youtube-1080p-4k/',
    title: 'Baixar vídeo do YouTube em 1080p, HD e 4K | MP Converte',
    description:
      'Baixe vídeos do YouTube em Full HD 1080p ou em 4K, quando o vídeo tiver. Veja o tamanho de cada qualidade e o que fazer se o arquivo 4K não abrir.',
    heading: 'Baixar vídeo do YouTube em 1080p, HD e 4K',
    lede: 'Escolha a resolução vendo o tamanho de cada opção. A lista mostra todas as qualidades que o vídeo tem, de 144p até a maior disponível, como 4K.',
    format: 'MP4',
    card: {
      label: 'Baixar em 1080p e 4K',
      text: 'H.264 até 1080p, AV1 acima disso, e o tamanho de cada opção antes de baixar.',
    },
    sections: [
      {
        title: 'H.264 até 1080p, AV1 acima disso',
        content: [
          'O YouTube só oferece H.264 até 1080p. Nas resoluções maiores, o vídeo vem em AV1, uma codificação mais nova e eficiente, mas que nem todo aparelho reproduz.',
          {
            table: [
              {
                format: '720p (HD) e 1080p (Full HD)',
                codec: 'H.264',
                use: 'Toca em qualquer celular, computador ou TV. A escolha mais segura.',
              },
              {
                format: '1440p e 2160p (4K)',
                codec: 'AV1',
                use: 'Mais nitidez para telas grandes. Arquivo bem maior, e aparelhos antigos podem não reproduzir.',
              },
            ],
          },
          'Até 1080p, o vídeo em H.264 e o áudio são juntados no MP4 sem recompressão, então a imagem mantém a qualidade que o YouTube entrega.',
        ],
      },
      {
        title: 'Tamanho dos arquivos',
        content: [
          'Cada linha da lista mostra o tamanho aproximado do arquivo, já somando imagem e som. Quanto maior a resolução, maior o arquivo: um vídeo em 4K pode ocupar várias vezes o espaço da versão em 1080p, e o download demora mais.',
        ],
      },
      {
        title: 'Se o vídeo em 4K não abrir',
        content: [
          {
            list: [
              'No Windows, instale a Extensão de Vídeo AV1, gratuita na Microsoft Store.',
              'Ou use um player que reproduz AV1, como o VLC.',
              'Em celulares e TVs mais antigos, sem suporte a AV1, baixe em 1080p.',
            ],
          },
        ],
      },
    ],
    faq: [
      AV1_NOT_PLAYING,
      {
        question: 'Por que o vídeo não tem a opção 4K?',
        answer:
          'A lista mostra só as qualidades que o YouTube oferece para aquele vídeo. Se ele foi enviado em 1080p, essa é a maior opção, e não dá para aumentar a resolução depois.',
      },
      {
        question: 'Qual a diferença entre HD, Full HD e 4K?',
        answer: 'HD é 720p, Full HD é 1080p e 4K é 2160p. Na lista, essa resolução aparece como 2160p (4K).',
      },
    ],
  },
  {
    path: '/facebook/',
    platform: 'facebook',
    title: 'Baixar vídeo do Facebook em MP4 ou MP3 | MP Converte',
    description:
      'Cole o link de um vídeo ou Reel público do Facebook e baixe em MP4, ou só o áudio em MP3. Direto no navegador do celular ou do computador.',
    heading: 'Baixar vídeo do Facebook',
    lede: 'Cole o link de um vídeo ou Reel público do Facebook e salve em MP4, ou só o áudio em MP3, pelo navegador do celular ou do computador.',
    format: 'MP4',
    card: {
      label: 'Baixar do Facebook',
      text: 'Vídeos e Reels públicos do Facebook em MP4, ou só o áudio em MP3.',
    },
    sections: [
      {
        title: 'Como baixar um vídeo do Facebook',
        content: [
          {
            steps: [
              {
                title: 'Copie o link',
                text: 'No app ou no site do Facebook, abra o vídeo ou o Reel, toque em Compartilhar e escolha Copiar link.',
              },
              {
                title: 'Busque o vídeo',
                text: 'Cole o link no campo acima e toque em Buscar vídeo. Aparecem as qualidades que o vídeo tem.',
              },
              {
                title: 'Baixe o arquivo',
                text: 'Escolha uma qualidade em Vídeo MP4, ou Áudio MP3, e clique em Baixar. O arquivo vai para a pasta de downloads do navegador.',
              },
            ],
          },
        ],
      },
      {
        title: 'O que dá para baixar do Facebook',
        content: [
          'O MP Converte não pede login nem senha. Por isso, funciona só com conteúdo público: o que abre no navegador sem entrar na conta.',
          {
            list: [
              'Vídeos e Reels públicos: sim.',
              'Transmissões ao vivo: só depois que terminam.',
              'Stories, vídeos de perfis privados, de grupos fechados e qualquer conteúdo que só aparece com login: não.',
            ],
          },
        ],
      },
      {
        title: 'Converter vídeo do Facebook em MP3',
        content: [
          'Quer só o som, como uma palestra, uma entrevista ou uma aula? Depois da busca, escolha Áudio MP3. O arquivo toca em qualquer celular, computador ou som de carro.',
        ],
      },
    ],
    faq: [
      {
        question: 'Preciso entrar na minha conta do Facebook?',
        answer:
          'Não. O MP Converte não pede login nem senha. Por isso, só funciona com vídeos e Reels públicos, que abrem no navegador sem entrar na conta.',
      },
      {
        question: 'Dá para baixar Stories ou vídeos de perfis privados?',
        answer:
          'Não. Stories, vídeos de perfis privados, de grupos fechados e qualquer conteúdo que só aparece com login não podem ser baixados.',
      },
      {
        question: 'Por que o download do Facebook falhou?',
        answer:
          'O vídeo pode ser privado, ter sido apagado, ter restrição de idade ou de região, ou exigir login. Confira se o link abre numa janela anônima do navegador. Se abrir e mesmo assim falhar, tente de novo mais tarde.',
      },
      {
        question: 'Posso baixar vários vídeos de uma vez?',
        answer: 'Não. O MP Converte baixa um vídeo por vez. Cole o link de cada vídeo que quiser baixar.',
      },
    ],
  },
  {
    path: '/instagram/',
    platform: 'instagram',
    title: 'Baixar Reels e vídeos do Instagram em MP4 | MP Converte',
    description:
      'Cole o link de um Reel ou vídeo público do Instagram e baixe em MP4 pelo navegador do celular ou do computador. Alguns podem não abrir sem login.',
    heading: 'Baixar Reels e vídeos do Instagram',
    lede: 'Cole o link de um Reel ou de um vídeo público do Instagram e salve em MP4, direto pelo navegador. Alguns posts só abrem com login e não podem ser baixados.',
    format: 'MP4',
    card: {
      label: 'Baixar do Instagram',
      text: 'Reels e vídeos públicos do Instagram em MP4.',
    },
    sections: [
      {
        title: 'Como copiar o link de um Reel',
        content: [
          {
            steps: [
              {
                title: 'Abra o Reel',
                text: 'No app do Instagram, abra o Reel ou o vídeo e toque no ícone de compartilhar.',
              },
              {
                title: 'Copie o link',
                text: 'Escolha Copiar link. O endereço costuma ter o formato instagram.com/reel/…',
              },
              {
                title: 'Cole e baixe',
                text: 'Cole no campo acima, toque em Buscar vídeo, escolha a qualidade em MP4 e clique em Baixar.',
              },
            ],
          },
        ],
      },
      {
        title: 'O que dá para baixar do Instagram',
        content: [
          'O MP Converte não pede login nem senha. Por isso, funciona só com conteúdo público: Reels e vídeos de perfis públicos, que abrem no navegador sem entrar na conta.',
          'Stories, Destaques, perfis privados e mensagens diretas não podem ser baixados. Às vezes o próprio Instagram só mostra uma publicação para quem está logado; nesses casos, o download também não funciona.',
        ],
      },
      {
        title: 'Reels na vertical e o som',
        content: [
          'O arquivo MP4 mantém a orientação vertical em que o Reel foi publicado, pronto para assistir no celular.',
          'Sem login, o Instagram às vezes entrega o Reel sem a faixa de áudio. Quando isso acontece, o vídeo baixado fica sem som, e não dá para recuperar o áudio por aqui.',
        ],
      },
    ],
    faq: [
      {
        question: 'Preciso entrar na minha conta do Instagram?',
        answer:
          'Não. O MP Converte não pede login nem senha. Por isso, só funciona com Reels e vídeos de perfis públicos, que abrem no navegador sem entrar na conta.',
      },
      {
        question: 'Dá para baixar Stories, Destaques ou vídeos de perfis privados?',
        answer: 'Não. Stories, Destaques, perfis privados e mensagens diretas não podem ser baixados.',
      },
      {
        question: 'Por que o download do Instagram falhou?',
        answer:
          'O Reel pode ser de um perfil privado, ter sido apagado ou exigir login para abrir. Confira se o link abre numa janela anônima do navegador. Se abrir e mesmo assim falhar, tente de novo mais tarde.',
      },
      {
        question: 'O Reel baixado fica deitado?',
        answer: 'Não. O arquivo MP4 mantém a orientação vertical em que o Reel foi publicado.',
      },
      {
        question: 'Por que o Reel baixado ficou sem som?',
        answer:
          'Sem login, o Instagram às vezes entrega só a imagem do Reel, sem a faixa de áudio. Nesses casos, o arquivo sai sem som e também não há áudio para salvar em MP3.',
      },
    ],
  },
]
