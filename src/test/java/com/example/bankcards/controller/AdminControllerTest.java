package com.example.bankcards.controller;

import com.example.bankcards.dto.CardCreateDto;
import com.example.bankcards.dto.CardDto;
import com.example.bankcards.dto.CardStatusUpdateDto;
import com.example.bankcards.dto.UserDto;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.security.JwtTokenProvider;
import com.example.bankcards.service.CardService;
import com.example.bankcards.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminController.class)
@AutoConfigureMockMvc(addFilters = false)
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private CardService cardService;

    @MockBean
    private UserService userService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCard_ShouldReturnCreated() throws Exception {
        CardCreateDto createDto = new CardCreateDto();
        createDto.setCardNumber("1234567890123456");
        createDto.setCardHolder("Test User");
        createDto.setExpiryDate(LocalDate.now().plusYears(1));
        createDto.setUserId(1L);
        createDto.setInitialBalance(BigDecimal.valueOf(1000));

        CardDto responseDto = new CardDto();
        responseDto.setId(1L);
        responseDto.setMaskedNumber("**** **** **** 3456");
        responseDto.setCardHolder("Test User");
        responseDto.setStatus(CardStatus.ACTIVE.toString());

        when(cardService.createCard(any(CardCreateDto.class))).thenReturn(responseDto);

        mockMvc.perform(post("/api/admin/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.maskedNumber").value("**** **** **** 3456"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllCards_ShouldReturnOk() throws Exception {
        mockMvc.perform(get("/api/admin/cards")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateCardStatus_ShouldReturnOk() throws Exception {
        CardStatusUpdateDto statusDto = new CardStatusUpdateDto();
        statusDto.setStatus(CardStatus.BLOCKED);

        CardDto responseDto = new CardDto();
        responseDto.setId(1L);
        responseDto.setStatus(CardStatus.BLOCKED.toString());

        when(cardService.updateCardStatus(any(Long.class), any(CardStatusUpdateDto.class))).thenReturn(responseDto);

        mockMvc.perform(put("/api/admin/cards/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteCard_ShouldReturnNoContent() throws Exception {
        mockMvc.perform(delete("/api/admin/cards/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllUsers_ShouldReturnOk() throws Exception {
        UserDto userDto = new UserDto();
        userDto.setId(1L);
        userDto.setUsername("admin");
        userDto.setEmail("admin@test.com");
        userDto.setRoles(new HashSet<>(Arrays.asList("ADMIN")));

        when(userService.getAllUsers()).thenReturn(Arrays.asList(userDto));

        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("admin"));
    }
}