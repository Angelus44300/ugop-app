package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ugop.app.api.dto.*;
import org.ugop.app.infrastructure.persistence.*;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRepository paymentRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public SubscriptionResponse createSubscription(SubscriptionRequest request) {
        MemberEntity member = memberRepository.findById(request.memberId())
                .orElseThrow(() -> new IllegalArgumentException("Adhérent non trouvé avec l'ID : " + request.memberId()));

        SubscriptionEntity subscription = SubscriptionEntity.builder()
                .member(member)
                .season(request.season())
                .amount(request.amount())
                .status("PENDING")
                .build();

        return toSubscriptionResponse(subscriptionRepository.save(subscription));
    }

    @Transactional(readOnly = true)
    public List<SubscriptionResponse> getSubscriptionsByMember(Long memberId) {
        return subscriptionRepository.findByMemberId(memberId).stream()
                .map(this::toSubscriptionResponse)
                .toList();
    }

    @Transactional
    public PaymentResponse addPayment(PaymentRequest request) {
        SubscriptionEntity subscription = subscriptionRepository.findById(request.subscriptionId())
                .orElseThrow(() -> new IllegalArgumentException("Cotisation non trouvée avec l'ID : " + request.subscriptionId()));

        PaymentEntity payment = PaymentEntity.builder()
                .subscription(subscription)
                .amount(request.amount())
                .paymentMethod(request.paymentMethod())
                .build();

        PaymentEntity savedPayment = paymentRepository.save(payment);

        // Mettre à jour le statut de la cotisation si le total payé couvre le montant
        BigDecimal totalPaid = paymentRepository.findBySubscriptionId(subscription.getId()).stream()
                .map(PaymentEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalPaid.compareTo(subscription.getAmount()) >= 0) {
            subscription.setStatus("PAID");
            subscriptionRepository.save(subscription);
        }

        return toPaymentResponse(savedPayment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsBySubscription(Long subscriptionId) {
        return paymentRepository.findBySubscriptionId(subscriptionId).stream()
                .map(this::toPaymentResponse)
                .toList();
    }

    private SubscriptionResponse toSubscriptionResponse(SubscriptionEntity entity) {
        return new SubscriptionResponse(
                entity.getId(),
                entity.getMember().getId(),
                entity.getSeason(),
                entity.getAmount(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }

    private PaymentResponse toPaymentResponse(PaymentEntity entity) {
        return new PaymentResponse(
                entity.getId(),
                entity.getSubscription().getId(),
                entity.getAmount(),
                entity.getPaymentMethod(),
                entity.getPaymentDate()
        );
    }
}