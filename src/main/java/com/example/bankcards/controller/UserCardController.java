package com.example.bankcards.controller;

import com.example.bankcards.dto.CardDto;
import com.example.bankcards.dto.TransferDto;
import com.example.bankcards.service.CardService;
import com.example.bankcards.service.TransferService;
import com.example.bankcards.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/user/cards")
@RequiredArgsConstructor
public class UserCardController {

    private final CardService cardService;
    private final TransferService transferService;
    private final UserService userService;

    private Long getCurrentUserId(String username) {
        return userService.getUserByUsername(username).getId();
    }

    @GetMapping
    public ResponseEntity<Page<CardDto>> getMyCards(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {

        Long userId = getCurrentUserId(userDetails.getUsername());
        return ResponseEntity.ok(cardService.getUserCards(userId, search, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CardDto> getCardById(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {

        Long userId = getCurrentUserId(userDetails.getUsername());
        return ResponseEntity.ok(cardService.getCardByIdAndUser(id, userId));
    }

    @GetMapping("/{id}/balance")
    public ResponseEntity<BigDecimal> getCardBalance(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {

        Long userId = getCurrentUserId(userDetails.getUsername());
        return ResponseEntity.ok(cardService.getCardBalance(id, userId));
    }

    @PostMapping("/{id}/block")
    public ResponseEntity<CardDto> requestCardBlock(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {

        Long userId = getCurrentUserId(userDetails.getUsername());
        return ResponseEntity.ok(cardService.requestCardBlock(id, userId));
    }

    @PostMapping("/transfer")
    public ResponseEntity<Void> transferBetweenMyCards(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody TransferDto transferDto) {

        Long userId = getCurrentUserId(userDetails.getUsername());
        transferService.transferBetweenUserCards(transferDto, userId);
        return ResponseEntity.ok().build();
    }
}
