package com.example.campaignpaymentsystem.repository;

import com.example.campaignpaymentsystem.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
}
