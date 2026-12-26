package com.restaurant.booking_service.model.entity;

import java.time.LocalDateTime;
import com.restaurant.booking_service.model.id.ReservationPlaceId;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One room or table held by a reservation. Create it with {@link Reservation#addPlace}. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@IdClass(ReservationPlaceId.class)
@Table(
        name = "reservation_places",
        check = @CheckConstraint(name = "reservation_places_check", constraint = "ends_at > starts_at"),
        indexes = @Index(name = "reservation_places_place_id_starts_at_idx", columnList = "place_id, starts_at"))
public class ReservationPlace {

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;

    /** Always the same as the reservation's times. */
    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private LocalDateTime endsAt;

    ReservationPlace(Reservation reservation, Place place) {
        this.reservation = reservation;
        this.place = place;
        copyTimes();
    }

    void copyTimes() {
        startsAt = reservation.getStartsAt();
        endsAt = reservation.getEndsAt();
    }
}
