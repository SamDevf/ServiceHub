package com.servicehub.api.controller;

import com.servicehub.api.config.SecurityConfig;
import com.servicehub.api.dto.ServicoRequestDTO;
import com.servicehub.api.dto.ServicoResponseDTO;
import com.servicehub.api.service.ServicoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ServicoController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class ServicoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ServicoService servicoService;

    @Test
    void getServicosRetornaListaJson() throws Exception {
        when(servicoService.listarServicos()).thenReturn(List.of(servicoResponse()));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/servicos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nome").value("Limpeza"))
                .andExpect(jsonPath("$[0].preco").value(125.50));
    }

    @Test
    void postServicoValidoRetornaCreatedEJson() throws Exception {
        when(servicoService.criarServico(any(ServicoRequestDTO.class))).thenReturn(servicoResponse());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/servicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Limpeza residencial",
                                  "descricao": "Limpeza completa da casa",
                                  "preco": 125.50,
                                  "categoria": "Casa",
                                  "ativo": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Limpeza"))
                .andExpect(jsonPath("$.ativo").value(true));

        verify(servicoService).criarServico(any(ServicoRequestDTO.class));
    }

    @Test
    void postServicoInvalidoRetornaBadRequestComErrosDeCampo() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/servicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "",
                                  "descricao": "",
                                  "preco": 0,
                                  "categoria": "",
                                  "ativo": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.details.nome").isArray())
                .andExpect(jsonPath("$.details.descricao").isArray())
                .andExpect(jsonPath("$.details.preco").isArray())
                .andExpect(jsonPath("$.details.ativo").isArray());
    }

    private ServicoResponseDTO servicoResponse() {
        return new ServicoResponseDTO(
                1L,
                "Limpeza",
                "Limpeza completa da casa",
                new BigDecimal("125.50"),
                "Casa",
                true,
                LocalDateTime.of(2026, 10, 30, 10, 0)
        );
    }
}
