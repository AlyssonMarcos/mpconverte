// Dados do site usados no build (canonical, og:url, JSON-LD e conferência do sitemap).
//
// DOMÍNIO: quando o domínio de produção for definido, troque o marcador abaixo e o de
// public/robots.txt e public/sitemap.xml (só esses três arquivos). No Git Bash, a partir de frontend/:
//   grep -rl 'https://SEU-DOMINIO' seo public | xargs sed -i 's#https://SEU-DOMINIO#https://seudominio.com.br#g'
// O build falha se o sitemap ou o robots.txt não usarem o mesmo endereço daqui.
export const SITE = {
  url: 'https://SEU-DOMINIO',
  name: 'MP Converte',
  language: 'pt-BR',
  locale: 'pt_BR',
}
