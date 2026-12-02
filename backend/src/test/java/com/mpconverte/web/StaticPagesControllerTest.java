package com.mpconverte.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class StaticPagesControllerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new StaticPagesController()).build();

    @Test
    void paginaComBarraEntregaOIndexDaPasta() throws Exception {
        mvc.perform(get("/converter-youtube-para-mp3/"))
                .andExpect(forwardedUrl("/converter-youtube-para-mp3/index.html"));
    }

    @Test
    void paginaSemBarraRedirecionaParaComBarra() throws Exception {
        mvc.perform(get("/baixar-shorts-youtube"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/baixar-shorts-youtube/"));
    }

    @Test
    void naoMexeNaApiNemEmArquivos() throws Exception {
        mvc.perform(get("/api/")).andExpect(status().isNotFound());
        mvc.perform(get("/api")).andExpect(status().isNotFound());
        mvc.perform(get("/actuator")).andExpect(status().isNotFound());
        mvc.perform(get("/robots.txt")).andExpect(status().isNotFound());
        mvc.perform(get("/api/info/abc")).andExpect(status().isNotFound());
    }
}
