import { FAQ, FORMAT_GUIDE, STEPS } from '../content'

function HowItWorks() {
  return (
    <section className="section" aria-labelledby="how-title">
      <h2 id="how-title" className="section__title">
        Como funciona
      </h2>
      <ol className="steps">
        {STEPS.map((step, index) => (
          <li key={step.title} className="steps__item">
            <span className="steps__number" aria-hidden="true">
              {index + 1}
            </span>
            <h3 className="steps__title">{step.title}</h3>
            <p className="steps__text">{step.text}</p>
          </li>
        ))}
      </ol>
    </section>
  )
}

function FormatsGuide() {
  return (
    <section className="section" aria-labelledby="formats-title">
      <h2 id="formats-title" className="section__title">
        Formatos e qualidades
      </h2>
      <div className="formats">
        <table className="formats__table">
          <thead>
            <tr>
              <th scope="col">Opção</th>
              <th scope="col">Codificação</th>
              <th scope="col">Quando usar</th>
            </tr>
          </thead>
          <tbody>
            {FORMAT_GUIDE.map((row) => (
              <tr key={row.format}>
                <th scope="row">{row.format}</th>
                <td data-label="Codificação">{row.codec}</td>
                <td data-label="Quando usar">{row.use}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  )
}

function Faq() {
  return (
    <section className="section" aria-labelledby="faq-title">
      <h2 id="faq-title" className="section__title">
        Perguntas frequentes
      </h2>
      <div className="faq">
        {FAQ.map((item) => (
          <details key={item.question} className="faq__item">
            <summary className="faq__question">{item.question}</summary>
            <p className="faq__answer">{item.answer}</p>
          </details>
        ))}
      </div>
    </section>
  )
}

function ResponsibleUse() {
  return (
    <section className="section section--note" aria-labelledby="use-title">
      <h2 id="use-title" className="section__title">
        Uso responsável
      </h2>
      <p className="section__text">
        Baixe vídeos que são seus, que têm licença livre (como Creative Commons) ou que o autor autorizou.
        Baixar conteúdo protegido sem permissão pode violar direitos autorais e os Termos de Serviço do
        YouTube. O MP Converte não guarda os arquivos: cada um é apagado do servidor pouco depois do
        download.
      </p>
    </section>
  )
}

export function InfoSections() {
  return (
    <div className="info">
      <HowItWorks />
      <FormatsGuide />
      <Faq />
      <ResponsibleUse />
    </div>
  )
}
