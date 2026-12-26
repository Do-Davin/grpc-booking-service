package com.restaurant.booking_service.model.entity;

import java.time.LocalDate;
import com.restaurant.booking_service.model.base.AuditModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "closed_dates",
        uniqueConstraints = @UniqueConstraint(
                name = "closed_dates_branch_id_closed_on_key",
                columnNames = {"branch_id", "closed_on"}))
public class ClosedDate extends AuditModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(name = "closed_on", nullable = false)
    private LocalDate closedOn;

    @Column(length = 255)
    private String reason;
}
