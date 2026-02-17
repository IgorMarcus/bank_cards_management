package com.example.bankcards.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CardCreateDto {
    @NotBlank(message = "Номер карты обязателен")
    @Pattern(regexp = "^[0-9]{16}$", message = "Номер карты должен содержать 16 цифр")
    private String cardNumber;

    @NotBlank(message = "Имя владельца обязательно")
    private String cardHolder;

    @NotNull(message = "Срок действия обязателен")
    private LocalDate expiryDate;

    @NotNull(message = "ID пользователя обязателен")
    private Long userId;

    @PositiveOrZero(message = "Баланс не может быть отрицательным")
    private BigDecimal initialBalance = BigDecimal.ZERO;
}
