package com.example.bankcards.service;

import com.example.bankcards.dto.TransferDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.exception.BusinessException;
import com.example.bankcards.exception.InsufficientFundsException;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.repository.CardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final CardRepository cardRepository;

    @Transactional
    public void transferBetweenUserCards(TransferDto transferDto, Long userId) {
        Card fromCard = cardRepository.findByIdAndUserId(transferDto.getFromCardId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Source card not found"));

        Card toCard = cardRepository.findByIdAndUserId(transferDto.getToCardId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Destination card not found"));

        if (fromCard.getId().equals(toCard.getId())) {
            throw new BusinessException("Cannot transfer to the same card");
        }

        validateCardForTransfer(fromCard, "Source");
        validateCardForTransfer(toCard, "Destination");

        if (fromCard.getBalance().compareTo(transferDto.getAmount()) < 0) {
            throw new InsufficientFundsException("Insufficient funds on source card");
        }

        if (transferDto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Transfer amount must be positive");
        }

        cardRepository.updateBalance(fromCard.getId(), transferDto.getAmount().negate());
        cardRepository.updateBalance(toCard.getId(), transferDto.getAmount());
    }

    private void validateCardForTransfer(Card card, String cardType) {
        if (card.getStatus() != CardStatus.ACTIVE) {
            throw new BusinessException(cardType + " card is not active");
        }

        if (card.getExpiryDate().isBefore(LocalDate.now())) {
            throw new BusinessException(cardType + " card has expired");
        }
    }
}