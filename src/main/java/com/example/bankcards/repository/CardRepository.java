package com.example.bankcards.repository;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, Long> {

    Page<Card> findByUserId(Long userId, Pageable pageable);

    Optional<Card> findByIdAndUserId(Long id, Long userId);

    List<Card> findByUserIdAndStatus(Long userId, CardStatus status);

    boolean existsByCardNumber(String cardNumber);

    @Query("SELECT c FROM Card c WHERE c.user.id = :userId AND " +
            "(LOWER(c.cardHolder) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "c.cardNumber LIKE CONCAT('%', :search, '%'))")
    Page<Card> searchUserCards(@Param("userId") Long userId,
                               @Param("search") String search,
                               Pageable pageable);

    @Modifying
    @Query("UPDATE Card c SET c.balance = c.balance + :amount WHERE c.id = :cardId")
    void updateBalance(@Param("cardId") Long cardId, @Param("amount") BigDecimal amount);

    @Query("SELECT c.balance FROM Card c WHERE c.id = :cardId")
    BigDecimal getBalance(@Param("cardId") Long cardId);
}
