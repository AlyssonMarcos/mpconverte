package com.mpconverte.web;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Homologação: o Spring serve o site compilado (frontend/dist), mas não entrega
 * pasta/index.html para /pasta/ como o nginx faz em produção. Este controller cobre isso
 * para as páginas do site (/converter-youtube-para-mp3/ etc.). Pasta que não existe
 * responde 404. /api e /actuator ficam de fora.
 */
@Controller
@Profile("homolog")
public class StaticPagesController {

    /** Um segmento só, letras minúsculas, números e hífen (sem ponto: arquivos passam direto). */
    private static final String PAGE = "{page:(?!api$|actuator$)[a-z0-9-]+}";

    @GetMapping("/" + PAGE + "/")
    public String page(@PathVariable String page) {
        return "forward:/" + page + "/index.html";
    }

    /** Igual ao nginx: /pagina sem barra redireciona para /pagina/. */
    @GetMapping("/" + PAGE)
    public String withoutSlash(@PathVariable String page) {
        return "redirect:/" + page + "/";
    }
}
