package com.example.bankcards.service;

import com.example.bankcards.dto.CardCreateDto;
import com.example.bankcards.dto.CardDto;
import com.example.bankcards.dto.CardStatusUpdateDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.BusinessException;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.util.CardMaskingUtil;
import com.example.bankcards.util.EncryptionUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final EncryptionUtil encryptionUtil;
    private final CardMaskingUtil cardMaskingUtil;

    @Transactional
    public CardDto createCard(CardCreateDto createDto) {
        try {
            if (cardRepository.existsByCardNumber(encryptionUtil.encrypt(createDto.getCardNumber()))) {
                throw new BusinessException("Card with this number already exists");
            }
        } catch (Exception e) {
            throw new BusinessException("Error processing card number");
        }

        User user = userRepository.findById(createDto.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + createDto.getUserId()));

        Card card = new Card();
        try {
            card.setCardNumber(encryptionUtil.encrypt(createDto.getCardNumber()));
        } catch (Exception e) {
            throw new BusinessException("Error encrypting card number");
        }
        card.setCardHolder(createDto.getCardHolder());
        card.setExpiryDate(createDto.getExpiryDate());
        card.setStatus(CardStatus.ACTIVE);
        card.setBalance(createDto.getInitialBalance() != null ? createDto.getInitialBalance() : BigDecimal.ZERO);
        card.setUser(user);

        Card savedCard = cardRepository.save(card);
        return convertToDto(savedCard);
    }

    @Transactional(readOnly = true)
    public Page<CardDto> getAllCards(Pageable pageable) {
        return cardRepository.findAll(pageable).map(this::convertToDto);
    }

    @Transactional(readOnly = true)
    public Page<CardDto> getUserCards(Long userId, String search, Pageable pageable) {
        if (search != null && !search.isEmpty()) {
            return cardRepository.searchUserCards(userId, search, pageable)
                    .map(this::convertToDto);
        }
        return cardRepository.findByUserId(userId, pageable)
                .map(this::convertToDto);
    }

    @Transactional(readOnly = true)
    public CardDto getCardById(Long id) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found with id: " + id));
        return convertToDto(card);
    }

    @Transactional(readOnly = true)
    public CardDto getCardByIdAndUser(Long id, Long userId) {
        Card card = cardRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found with id: " + id));
        return convertToDto(card);
    }

    @Transactional(readOnly = true)
    public BigDecimal getCardBalance(Long id, Long userId) {
        Card card = cardRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found with id: " + id));
        return card.getBalance();
    }

    @Transactional
    public CardDto updateCardStatus(Long id, CardStatusUpdateDto statusDto) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found with id: " + id));

        card.setStatus(statusDto.getStatus());
        Card updatedCard = cardRepository.save(card);
        return convertToDto(updatedCard);
    }

    @Transactional
    public CardDto requestCardBlock(Long id, Long userId) {
        Card card = cardRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found with id: " + id));

        card.setStatus(CardStatus.BLOCKED);
        Card updatedCard = cardRepository.save(card);
        return convertToDto(updatedCard);
    }

    @Transactional
    public void deleteCard(Long id) {
        if (!cardRepository.existsById(id)) {
            throw new ResourceNotFoundException("Card not found with id: " + id);
        }
        cardRepository.deleteById(id);
    }

    private CardDto convertToDto(Card card) {
        CardDto dto = new CardDto();
        dto.setId(card.getId());

        try {
            String decryptedNumber = encryptionUtil.decrypt(card.getCardNumber());
            dto.setMaskedNumber(cardMaskingUtil.maskCardNumber(decryptedNumber));
        } catch (Exception e) {
            dto.setMaskedNumber("ERROR");
        }

        dto.setCardHolder(card.getCardHolder());
        dto.setExpiryDate(card.getExpiryDate());
        dto.setStatus(card.getStatus().toString());
        dto.setBalance(card.getBalance());
        dto.setUserId(card.getUser().getId());
        return dto;
    }
}
