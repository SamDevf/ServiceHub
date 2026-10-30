package com.servicehub.api;

import com.servicehub.api.repository.ServicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
class ServicoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ServicoRepository servicoRepository;

    @BeforeEach
    void limparBanco() {
        servicoRepository.deleteAll();
    }

    @Test
    void criarServicoEConsultarPersistencia() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/servicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Limpeza <premium>",
                                  "descricao": "Limpeza completa da casa",
                                  "preco": 125.50,
                                  "categoria": "Casa",
                                  "ativo": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Limpeza &lt;premium&gt;"));

        assertEquals(1, servicoRepository.count());
        Long id = servicoRepository.findAll().get(0).getId();

        mockMvc.perform(MockMvcRequestBuilders.get("/api/servicos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("Limpeza &lt;premium&gt;"))
                .andExpect(jsonPath("$.preco").value(125.50));

        assertEquals("Limpeza &lt;premium&gt;",
                servicoRepository.findById(id).orElseThrow().getNome());
    }
}
