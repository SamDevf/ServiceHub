package com.servicehub.api.service;

import com.servicehub.api.dto.ServicoRequestDTO;
import com.servicehub.api.dto.ServicoResponseDTO;
import com.servicehub.api.exception.ResourceNotFoundException;
import com.servicehub.api.model.Servico;
import com.servicehub.api.repository.ServicoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoServiceTest {

    @Mock
    private ServicoRepository servicoRepository;

    @InjectMocks
    private ServicoService servicoService;

    @Test
    void criarServicoEscapaTextoAntesDeSalvar() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 10, 30, 10, 0);
        when(servicoRepository.save(any(Servico.class))).thenAnswer(invocation -> {
            Servico servico = invocation.getArgument(0);
            servico.setId(1L);
            servico.setDataCriacao(createdAt);
            return servico;
        });

        ServicoResponseDTO response = servicoService.criarServico(request("Limpeza <premium>"));

        ArgumentCaptor<Servico> captor = ArgumentCaptor.forClass(Servico.class);
        verify(servicoRepository).save(captor.capture());
        assertEquals("Limpeza &lt;premium&gt;", captor.getValue().getNome());
        assertEquals("Casa &amp; Jardim", captor.getValue().getCategoria());
        assertEquals("Limpeza completa da casa", response.descricao());
        assertEquals(1L, response.id());
    }

    @Test
    void listarServicosRetornaTodosOsServicos() {
        when(servicoRepository.findAll()).thenReturn(List.of(servico(1L, "Limpeza")));

        List<ServicoResponseDTO> result = servicoService.listarServicos();

        assertEquals(1, result.size());
        assertEquals("Limpeza", result.get(0).nome());
    }

    @Test
    void buscarPorIdRetornaServicoExistente() {
        when(servicoRepository.findById(1L)).thenReturn(Optional.of(servico(1L, "Limpeza")));

        ServicoResponseDTO response = servicoService.buscarPorId(1L);

        assertEquals(1L, response.id());
        assertEquals("Limpeza", response.nome());
    }

    @Test
    void buscarPorIdInexistenteLancaResourceNotFoundException() {
        when(servicoRepository.findById(9L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> servicoService.buscarPorId(9L)
        );

        assertTrue(exception.getMessage().contains("9"));
    }

    @Test
    void atualizarServicoAtualizaCamposEEscapaTexto() {
        Servico servico = servico(1L, "Nome antigo");
        when(servicoRepository.findById(1L)).thenReturn(Optional.of(servico));
        when(servicoRepository.save(any(Servico.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ServicoResponseDTO response = servicoService.atualizarServico(1L, request("Novo <nome>"));

        assertEquals("Novo &lt;nome&gt;", response.nome());
        assertEquals("Casa &amp; Jardim", response.categoria());
        assertEquals(new BigDecimal("125.50"), response.preco());
    }

    @Test
    void atualizarServicoInexistenteLancaResourceNotFoundException() {
        when(servicoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> servicoService.atualizarServico(9L, request("Novo nome")));
        verify(servicoRepository, never()).save(any(Servico.class));
    }

    @Test
    void deletarServicoExistenteRemoveRegistro() {
        when(servicoRepository.existsById(1L)).thenReturn(true);

        servicoService.deletarServico(1L);

        verify(servicoRepository).deleteById(1L);
    }

    @Test
    void deletarServicoInexistenteLancaResourceNotFoundException() {
        when(servicoRepository.existsById(9L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> servicoService.deletarServico(9L));
        verify(servicoRepository, never()).deleteById(9L);
    }

    private ServicoRequestDTO request(String nome) {
        return new ServicoRequestDTO(
                nome,
                "Limpeza completa da casa",
                new BigDecimal("125.50"),
                "Casa & Jardim",
                true
        );
    }

    private Servico servico(Long id, String nome) {
        return Servico.builder()
                .id(id)
                .nome(nome)
                .descricao("Limpeza completa da casa")
                .preco(new BigDecimal("125.50"))
                .categoria("Casa")
                .ativo(true)
                .dataCriacao(LocalDateTime.of(2026, 10, 30, 10, 0))
                .build();
    }
}
