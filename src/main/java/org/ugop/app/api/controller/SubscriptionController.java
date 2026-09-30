package org.ugop.app.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.ugop.app.api.dto.*;
import org.ugop.app.application.service.SubscriptionService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
@Tag(name = "3. Cotisations & Règlements", description = "Gestion des adhésions annuelles et encaissements")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLABORATOR')")
    @Operation(summary = "Créer une cotisation", description = "Associe une nouvelle cotisation annuelle à un adhérent.")
    public ResponseEntity<SubscriptionResponse> createSubscription(@Valid @RequestBody SubscriptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(subscriptionService.createSubscription(request));
    }

    @GetMapping("/member/{memberId}")
    @Operation(summary = "Obtenir les cotisations d'un adhérent")
    public ResponseEntity<List<SubscriptionResponse>> getSubscriptionsByMember(@PathVariable Long memberId) {
        return ResponseEntity.ok(subscriptionService.getSubscriptionsByMember(memberId));
    }

    @PostMapping("/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLABORATOR')")
    @Operation(summary = "Enregistrer un paiement", description = "Ajoute un règlement à une cotisation. Bascule automatiquement en 'PAID' si le montant est entièrement réglé.")
    public ResponseEntity<PaymentResponse> addPayment(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(subscriptionService.addPayment(request));
    }

    @GetMapping("/{subscriptionId}/payments")
    @Operation(summary = "Lister les paiements d'une cotisation")
    public ResponseEntity<List<PaymentResponse>> getPaymentsBySubscription(@PathVariable Long subscriptionId) {
        return ResponseEntity.ok(subscriptionService.getPaymentsBySubscription(subscriptionId));
    }
}