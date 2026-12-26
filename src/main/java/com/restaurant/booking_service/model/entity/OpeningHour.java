package com.restaurant.booking_service.model.entity;

import java.time.LocalTime;
import com.restaurant.booking_service.model.base.AuditModel;
import jakarta.persistence.CheckConstraint;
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
        name = "opening_hours",
        uniqueConstraints = @UniqueConstraint(
                name = "opening_hours_branch_id_day_of_week_opens_at_key",
                columnNames = {"branch_id", "day_of_week", "opens_at"}),
        check = {
                @CheckConstraint(name = "opening_hours_day_of_week_check", constraint = "day_of_week between 1 and 7"),
                @CheckConstraint(name = "opening_hours_check", constraint = "closes_at <> opens_at")
        })
public class OpeningHour extends AuditModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    /** 1 = Monday, 7 = Sunday. */
    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;

    @Column(name = "opens_at", nullable = false)
    private LocalTime opensAt;

    /** Earlier than opensAt means the branch closes after midnight. */
    @Column(name = "closes_at", nullable = false)
    private LocalTime closesAt;
}
