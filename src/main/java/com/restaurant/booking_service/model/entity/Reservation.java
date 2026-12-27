package com.restaurant.booking_service.model.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import com.restaurant.booking_service.model.base.AuditModel;
import com.restaurant.booking_service.model.enums.CancelledBy;
import com.restaurant.booking_service.model.enums.ReservationStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "reservations",
        uniqueConstraints = @UniqueConstraint(name = "reservations_request_id_key", columnNames = "request_id"),
        check = {
                @CheckConstraint(name = "reservations_party_size_check", constraint = "party_size > 0"),
                @CheckConstraint(name = "reservations_check", constraint = "ends_at > starts_at")
        },
        indexes = {
                @Index(name = "reservations_branch_id_starts_at_idx", columnList = "branch_id, starts_at"),
                @Index(name = "reservations_customer_id_idx", columnList = "customer_id")
        })
public class Reservation extends AuditModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** Made by the client. A retry sends the same one, so the booking isn't saved twice. */
    @Column(name = "request_id", nullable = false)
    private UUID requestId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "party_size", nullable = false)
    private Integer partySize;

    @Setter(AccessLevel.NONE) // use setTimes
    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @Setter(AccessLevel.NONE) // use setTimes
    @Column(name = "ends_at", nullable = false)
    private LocalDateTime endsAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private ReservationStatus status = ReservationStatus.PENDING;

    /** Why it was rejected or cancelled. */
    @Column(name = "status_reason", length = 255)
    private String statusReason;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "cancelled_by")
    private CancelledBy cancelledBy;

    @Column(columnDefinition = "text")
    private String notes;

    /** The rooms and tables this reservation holds. Clear the list to free them. */
    @Setter(AccessLevel.NONE) // use addPlace
    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReservationPlace> places = new ArrayList<>();

    public void addPlace(Place place) {
        places.add(new ReservationPlace(this, place));
    }

    /** Also updates the times in reservation_places, which prevent_double_booking checks. */
    public void setTimes(LocalDateTime startsAt, LocalDateTime endsAt) {
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        places.forEach(ReservationPlace::copyTimes);
    }
}
