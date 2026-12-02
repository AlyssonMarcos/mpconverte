// Textos de todas as páginas do site. O build (frontend/seo/) gera, a partir daqui, o HTML
// estático de cada página: metas, conteúdo visível e JSON-LD. Assim as perguntas frequentes
// visíveis e as do JSON-LD saem sempre iguais.
//
// Mantenha em sincronia com a configuração do servidor: FILE_TTL (padrão 30 min),
// MAX_VIDEO_DURATION (3h), MAX_FILE_SIZE (4 GB) e o limite de tentativas do nginx
// (10 buscas/downloads por minuto).
//
// Formato das seções: { title, content: [...] }. Cada item de content é um parágrafo (texto)
// ou um bloco: { list: [textos] }, { steps: [{ title, text }] } ou
// { table: [{ format, codec, use }] }.
//
// Página nova: acrescente em PAGES, crie a pasta com o index.html (copie de uma página
// existente) e inclua a URL em public/sitemap.xml. O build avisa se faltar alguma coisa.

export const STEPS = [
  {
    title: 'Cole o link',
    text: 'Copie o endereço do vídeo no YouTube, pelo navegador ou pelo botão Compartilhar do app, e cole no campo acima.',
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

export const FORMAT_GUIDE = [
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
const QUALITIES_MISSING = {
  question: 'Por que algumas qualidades não aparecem?',
  answer:
    'A lista mostra só o que o YouTube oferece para aquele vídeo. Vídeos antigos ou enviados em baixa resolução têm menos opções.',
}

const AV1_NOT_PLAYING = {
  question: 'Baixei em 1440p ou 4K e o vídeo não abre. O que fazer?',
  answer:
    'Nessas resoluções o YouTube só entrega vídeo em AV1. No Windows, instale a Extensão de Vídeo AV1, gratuita na Microsoft Store, ou use um player como o VLC. Se preferir não instalar nada, baixe em 1080p, que toca em qualquer aparelho.',
}

const SIZE_ESTIMATE = {
  question: 'O tamanho mostrado é exato?',
  answer: 'É uma estimativa informada pelo YouTube. O arquivo final costuma ficar bem próximo do valor da lista.',
}

export const FAQ = [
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
    question: 'Existe limite de duração ou de tamanho?',
    answer:
      'Sim. Vídeos de até 3 horas podem ser baixados, e cada arquivo pode ter até 4 GB. Qualidades que passam desse tamanho não aparecem na lista. Transmissões ao vivo só podem ser baixadas depois que terminam.',
  },
  {
    question: 'Por quanto tempo o arquivo fica disponível?',
    answer:
      'Cerca de 30 minutos depois de pronto. Nesse período você pode usar "Baixar o arquivo de novo". Depois disso ele é apagado do servidor e nada fica guardado.',
  },
  {
    question: 'Por que o download falhou?',
    answer:
      'Vídeos privados, com restrição de idade, ao vivo ou bloqueados na região do servidor não podem ser baixados. Confira se o vídeo abre normalmente sem login e tente de novo.',
  },
  {
    question: 'Apareceu "Muitos downloads em andamento" ou "Muitas tentativas seguidas". E agora?',
    answer:
      'Para continuar rápido para todo mundo, o servidor processa poucos downloads ao mesmo tempo e aceita até 10 buscas ou downloads por minuto de cada pessoa. Espere um minuto e tente de novo.',
  },
]

export const RESPONSIBLE_USE =
  'Baixe vídeos que são seus, que têm licença livre (como Creative Commons) ou que o autor autorizou. ' +
  'Baixar conteúdo protegido sem permissão pode violar direitos autorais e os Termos de Serviço do ' +
  'YouTube. O MP Converte não guarda os arquivos: cada um é apagado do servidor pouco depois do download.'

export const FOOTNOTE = 'O MP Converte não tem ligação com o YouTube nem com o Google.'

/**
 * Uma entrada por página. path = URL (com barra no fim) e pasta do index.html.
 * title até ~60 caracteres, description até ~155. format = formato que a ferramenta já
 * mostra selecionado depois da busca. card = como a página aparece em "Outras formas de usar".
 */
export const PAGES = [
  {
    path: '/',
    title: 'MP Converte: baixar vídeo do YouTube em MP4 ou MP3',
    description:
      'Cole o link e baixe vídeos do YouTube em MP4, até 4K quando o vídeo tiver, ou só o áudio em MP3. Direto no navegador, sem instalar nada.',
    heading: 'MP Converte',
    isBrandHeading: true,
    lede: 'Cole um link do YouTube e baixe o vídeo em MP4 ou só o áudio em MP3.',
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
    path: '/converter-youtube-para-mp3/',
    title: 'Converter vídeo do YouTube para MP3 | MP Converte',
    description:
      'Extraia o áudio de vídeos do YouTube em MP3, na melhor qualidade disponível. Bom para aulas, podcasts e entrevistas de até 3 horas.',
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
          'Dá para converter vídeos de até 3 horas. Transmissões ao vivo só podem ser convertidas depois que terminam.',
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
        question: 'Dá para converter uma aula ou um podcast longo?',
        answer:
          'Sim, desde que o vídeo tenha até 3 horas. Vídeos mais longos são recusados, e transmissões ao vivo só podem ser convertidas depois que terminam.',
      },
      {
        question: 'Posso converter uma playlist inteira para MP3?',
        answer:
          'Não. Se você colar o link de uma playlist ou de um canal, só o primeiro vídeo é usado. Para converter outros, cole o link de cada vídeo.',
      },
      {
        question: 'Onde o MP3 fica salvo?',
        answer:
          'Na pasta de downloads do seu navegador. O arquivo fica disponível no servidor por cerca de 30 minutos, e nesse período você pode usar "Baixar o arquivo de novo". Depois disso ele é apagado.',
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
      {
        question: 'Existe limite de tamanho?',
        answer:
          'Sim. Cada arquivo pode ter até 4 GB, e qualidades que passam disso não aparecem na lista. Os vídeos podem ter até 3 horas.',
      },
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
          'Cada arquivo pode ter até 4 GB. Qualidades que passam disso não aparecem na lista, e os vídeos podem ter até 3 horas.',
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
      {
        question: 'Existe limite de tamanho para vídeos em 4K?',
        answer:
          'Sim. Cada arquivo pode ter até 4 GB. Qualidades que passam desse tamanho não aparecem na lista; nesse caso, escolha uma resolução menor.',
      },
    ],
  },
]
