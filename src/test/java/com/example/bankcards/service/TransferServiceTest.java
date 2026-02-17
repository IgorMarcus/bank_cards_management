package com.example.bankcards.service;

import com.example.bankcards.dto.TransferDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.BusinessException;
import com.example.bankcards.exception.InsufficientFundsException;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.repository.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private TransferService transferService;

    private User testUser;
    private Card fromCard;
    private Card toCard;
    private TransferDto transferDto;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);

        fromCard = new Card();
        fromCard.setId(1L);
        fromCard.setBalance(BigDecimal.valueOf(1000));
        fromCard.setStatus(CardStatus.ACTIVE);
        fromCard.setExpiryDate(LocalDate.now().plusYears(1));
        fromCard.setUser(testUser);

        toCard = new Card();
        toCard.setId(2L);
        toCard.setBalance(BigDecimal.valueOf(500));
        toCard.setStatus(CardStatus.ACTIVE);
        toCard.setExpiryDate(LocalDate.now().plusYears(1));
        toCard.setUser(testUser);

        transferDto = new TransferDto();
        transferDto.setFromCardId(1L);
        transferDto.setToCardId(2L);
        transferDto.setAmount(BigDecimal.valueOf(200));
    }

    @Test
    void transferBetweenUserCards_Success() {
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));

        transferService.transferBetweenUserCards(transferDto, 1L);

        verify(cardRepository).updateBalance(1L, BigDecimal.valueOf(-200));
        verify(cardRepository).updateBalance(2L, BigDecimal.valueOf(200));
    }

    @Test
    void transferBetweenUserCards_FromCardNotFound_ThrowsException() {
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.transferBetweenUserCards(transferDto, 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Source card not found");
    }

    @Test
    void transferBetweenUserCards_ToCardNotFound_ThrowsException() {
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.transferBetweenUserCards(transferDto, 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Destination card not found");
    }

    @Test
    void transferBetweenUserCards_SameCard_ThrowsException() {
        transferDto.setToCardId(1L);
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));

        assertThatThrownBy(() -> transferService.transferBetweenUserCards(transferDto, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Cannot transfer to the same card");
    }

    @Test
    void transferBetweenUserCards_FromCardInactive_ThrowsException() {
        fromCard.setStatus(CardStatus.BLOCKED);

        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transferBetweenUserCards(transferDto, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Source card is not active");
    }

    @Test
    void transferBetweenUserCards_ToCardInactive_ThrowsException() {
        toCard.setStatus(CardStatus.BLOCKED);

        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transferBetweenUserCards(transferDto, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Destination card is not active");
    }

    @Test
    void transferBetweenUserCards_FromCardExpired_ThrowsException() {
        fromCard.setExpiryDate(LocalDate.now().minusDays(1));

        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transferBetweenUserCards(transferDto, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Source card has expired");
    }

    @Test
    void transferBetweenUserCards_InsufficientFunds_ThrowsException() {
        transferDto.setAmount(BigDecimal.valueOf(2000));

        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transferBetweenUserCards(transferDto, 1L))
                .isInstanceOf(InsufficientFundsException.class)
                .hasMessageContaining("Insufficient funds");
    }

    @Test
    void transferBetweenUserCards_NegativeAmount_ThrowsException() {
        transferDto.setAmount(BigDecimal.valueOf(-100));

        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transferBetweenUserCards(transferDto, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Transfer amount must be positive");
    }
}