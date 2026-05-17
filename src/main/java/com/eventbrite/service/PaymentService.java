package com.eventbrite.service;

import com.eventbrite.dto.PaymentDTO;
import com.eventbrite.entity.Payment;
import com.eventbrite.exception.ResourceNotFoundException;
import com.eventbrite.exception.UnauthorizedException;
import com.eventbrite.repository.PaymentRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public PaymentDTO getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + id));
        ensureAdminOrOwnerOrOrganizer(payment);
        return convertToDTO(payment);
    }

    @Transactional(readOnly = true)
    public PaymentDTO getPaymentByTransactionId(String transactionId) {
        Payment payment = paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with transactionId: " + transactionId));
        ensureAdminOrOwnerOrOrganizer(payment);
        return convertToDTO(payment);
    }

    private PaymentDTO convertToDTO(Payment payment) {
        return new PaymentDTO(
                payment.getId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getTransactionId(),
                payment.getCreatedAt(),
                payment.getCompletedAt()
        );
    }

    private void ensureAdminOrOwnerOrOrganizer(Payment payment) {
        if (payment == null || payment.getBooking() == null || payment.getBooking().getUser() == null
                || payment.getBooking().getTicket() == null || payment.getBooking().getTicket().getEvent() == null
                || payment.getBooking().getTicket().getEvent().getOrganizer() == null
                || payment.getBooking().getTicket().getEvent().getOrganizer().getUser() == null) {
            throw new ResourceNotFoundException("Payment details incomplete");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        boolean isOwner = payment.getBooking().getUser().getEmail().equals(authentication.getName());
        boolean isOrganizer = payment.getBooking().getTicket().getEvent().getOrganizer().getUser().getEmail()
                .equals(authentication.getName());
        if (!isAdmin && !isOwner && !isOrganizer) {
            throw new UnauthorizedException("You are not allowed to access this payment");
        }
    }
}
