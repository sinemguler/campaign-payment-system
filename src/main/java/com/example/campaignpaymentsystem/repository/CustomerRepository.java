package com.example.campaignpaymentsystem.repository;

import com.example.campaignpaymentsystem.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

}
