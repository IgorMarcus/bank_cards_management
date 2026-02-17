package com.example.bankcards.controller;

import com.example.bankcards.dto.CardDto;
import com.example.bankcards.dto.TransferDto;
import com.example.bankcards.dto.UserDto;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.security.JwtTokenProvider;
import com.example.bankcards.service.CardService;
import com.example.bankcards.service.TransferService;
import com.example.bankcards.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserCardController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserCardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private CardService cardService;

    @MockBean
    private TransferService transferService;

    @MockBean
    private UserService userService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(username = "user")
    void getMyCards_ShouldReturnOk() throws Exception {
        UserDto userDto = new UserDto();
        userDto.setId(2L);

        CardDto cardDto = new CardDto();
        cardDto.setId(1L);
        cardDto.setMaskedNumber("**** **** **** 5555");

        Page<CardDto> page = new PageImpl<>(List.of(cardDto), PageRequest.of(0, 10), 1);

        when(userService.getUserByUsername(anyString())).thenReturn(userDto);
        when(cardService.getUserCards(eq(2L), any(), any())).thenReturn(page);

        mockMvc.perform(get("/api/user/cards")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1L));
    }

    @Test
    @WithMockUser(username = "user")
    void getCardBalance_ShouldReturnOk() throws Exception {
        UserDto userDto = new UserDto();
        userDto.setId(2L);

        when(userService.getUserByUsername(anyString())).thenReturn(userDto);
        when(cardService.getCardBalance(anyLong(), anyLong())).thenReturn(BigDecimal.valueOf(5000));

        mockMvc.perform(get("/api/user/cards/1/balance"))
                .andExpect(status().isOk())
                .andExpect(content().string("5000"));
    }

    @Test
    @WithMockUser(username = "user")
    void requestCardBlock_ShouldReturnOk() throws Exception {
        UserDto userDto = new UserDto();
        userDto.setId(2L);

        CardDto cardDto = new CardDto();
        cardDto.setId(1L);
        cardDto.setStatus(CardStatus.BLOCKED.toString());

        when(userService.getUserByUsername(anyString())).thenReturn(userDto);
        when(cardService.requestCardBlock(eq(1L), eq(2L))).thenReturn(cardDto);

        mockMvc.perform(post("/api/user/cards/1/block"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));
    }

    @Test
    @WithMockUser(username = "user")
    void transferBetweenMyCards_ShouldReturnOk() throws Exception {
        TransferDto transferDto = new TransferDto();
        transferDto.setFromCardId(1L);
        transferDto.setToCardId(2L);
        transferDto.setAmount(BigDecimal.valueOf(500));

        when(userService.getUserByUsername(anyString())).thenReturn(new com.example.bankcards.dto.UserDto());

        mockMvc.perform(post("/api/user/cards/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferDto)))
                .andExpect(status().isOk());
    }
}