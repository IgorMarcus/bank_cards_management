package com.example.bankcards.service;

import com.example.bankcards.dto.CardCreateDto;
import com.example.bankcards.dto.CardDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.BusinessException;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.util.CardMaskingUtil;
import com.example.bankcards.util.EncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import com.example.bankcards.dto.CardStatusUpdateDto;

import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EncryptionUtil encryptionUtil;

    @Mock
    private CardMaskingUtil cardMaskingUtil;

    @InjectMocks
    private CardService cardService;

    private User testUser;
    private Card testCard;
    private CardCreateDto createDto;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");

        testCard = new Card();
        testCard.setId(1L);
        testCard.setCardNumber("encrypted123");
        testCard.setCardHolder("Test User");
        testCard.setExpiryDate(LocalDate.now().plusYears(1));
        testCard.setStatus(CardStatus.ACTIVE);
        testCard.setBalance(BigDecimal.valueOf(1000));
        testCard.setUser(testUser);

        createDto = new CardCreateDto();
        createDto.setCardNumber("1234567890123456");
        createDto.setCardHolder("Test User");
        createDto.setExpiryDate(LocalDate.now().plusYears(1));
        createDto.setUserId(1L);
        createDto.setInitialBalance(BigDecimal.valueOf(1000));
    }

    @Test
    void createCard_Success() throws Exception {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(cardRepository.existsByCardNumber(any())).thenReturn(false);
        when(encryptionUtil.encrypt(any())).thenReturn("encrypted123");
        when(cardRepository.save(any(Card.class))).thenReturn(testCard);
        when(cardMaskingUtil.maskCardNumber(any())).thenReturn("**** **** **** 3456");

        CardDto result = cardService.createCard(createDto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        verify(cardRepository).save(any(Card.class));
    }

    @Test
    void createCard_DuplicateNumber_ThrowsException() throws Exception {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(encryptionUtil.encrypt(any())).thenReturn("encrypted123");
        when(cardRepository.existsByCardNumber("encrypted123")).thenReturn(true);

        assertThatThrownBy(() -> cardService.createCard(createDto))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Error processing card number");
    }

    @Test
    void createCard_UserNotFound_ThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.createCard(createDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    void getCardByIdAndUser_Success() throws Exception {
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(testCard));
        when(encryptionUtil.decrypt(any())).thenReturn("1234567890123456");
        when(cardMaskingUtil.maskCardNumber(any())).thenReturn("**** **** **** 3456");

        CardDto result = cardService.getCardByIdAndUser(1L, 1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getCardByIdAndUser_NotFound_ThrowsException() {
        when(cardRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.getCardByIdAndUser(99L, 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Card not found");
    }

    @Test
    void requestCardBlock_Success() throws Exception {
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(testCard));
        when(cardRepository.save(any(Card.class))).thenReturn(testCard);
        when(encryptionUtil.decrypt(any())).thenReturn("1234567890123456");
        when(cardMaskingUtil.maskCardNumber(any())).thenReturn("**** **** **** 3456");

        CardDto result = cardService.requestCardBlock(1L, 1L);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(CardStatus.BLOCKED.toString());
    }

    @Test
    void deleteCard_Success() {
        when(cardRepository.existsById(1L)).thenReturn(true);
        doNothing().when(cardRepository).deleteById(1L);

        cardService.deleteCard(1L);

        verify(cardRepository).deleteById(1L);
    }

    @Test
    void deleteCard_NotFound_ThrowsException() {
        when(cardRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> cardService.deleteCard(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Card not found");
    }
}
