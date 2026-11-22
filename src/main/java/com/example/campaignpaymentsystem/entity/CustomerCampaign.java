package com.example.campaignpaymentsystem.entity;

import com.example.campaignpaymentsystem.enums.CustomerCampaignStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(
        name = "customer_campaign",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"customer_id", "campaign_id"})
        }
)
public class CustomerCampaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    @ManyToOne
    @JoinColumn(name = "customer_id")
    private Customer customer;
    @ManyToOne
    @JoinColumn(name = "campaign_id")
    private Campaign campaign;
    @Column(name = "joined_at")
    private LocalDateTime joinedAt;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private CustomerCampaignStatus customerCampaignStatus;
}
