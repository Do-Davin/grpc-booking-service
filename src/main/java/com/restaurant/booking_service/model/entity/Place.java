package com.restaurant.booking_service.model.entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import com.restaurant.booking_service.model.base.AuditModel;
import com.restaurant.booking_service.model.enums.PlaceType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/** Everything a customer can book: private rooms and dining tables. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "places",
        uniqueConstraints = @UniqueConstraint(
                name = "places_branch_id_type_name_key",
                columnNames = {"branch_id", "type", "name"}),
        check = @CheckConstraint(name = "places_capacity_check", constraint = "capacity > 0"))
public class Place extends AuditModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private PlaceType type;

    /** Room name or table number. */
    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private Integer capacity;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
