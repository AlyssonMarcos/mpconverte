// Textos das seções informativas da página. Mantenha em sincronia com a configuração do
// servidor: FILE_TTL (padrão 30 min), MAX_VIDEO_DURATION (3h), MAX_FILE_SIZE (4 GB) e o
// limite de tentativas do nginx (10 buscas/downloads por minuto).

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

export const FAQ = [
  {
    question: 'Por que algumas qualidades não aparecem?',
    answer:
      'A lista mostra só o que o YouTube oferece para aquele vídeo. Vídeos antigos ou enviados em baixa resolução têm menos opções.',
  },
  {
    question: 'Baixei em 1440p ou 4K e o vídeo não abre. O que fazer?',
    answer:
      'Nessas resoluções o YouTube só entrega vídeo em AV1. No Windows, instale a Extensão de Vídeo AV1, gratuita na Microsoft Store, ou use um player como o VLC. Se preferir não instalar nada, baixe em 1080p, que toca em qualquer aparelho.',
  },
  {
    question: 'O tamanho mostrado é exato?',
    answer: 'É uma estimativa informada pelo YouTube. O arquivo final costuma ficar bem próximo do valor da lista.',
  },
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
