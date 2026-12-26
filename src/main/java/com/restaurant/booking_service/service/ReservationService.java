package com.restaurant.booking_service.service;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import com.restaurant.booking_service.model.entity.Place;
import com.restaurant.booking_service.model.entity.Reservation;
import com.restaurant.booking_service.model.entity.ReservationPlace;

@Service
public class ReservationService {

    public void addPlace(Reservation reservation, Place place) {
        ReservationPlace reservationPlace = new ReservationPlace();
        reservationPlace.setReservation(reservation);
        reservationPlace.setPlace(place);
        reservationPlace.setStartsAt(reservation.getStartsAt());
        reservationPlace.setEndsAt(reservation.getEndsAt());
        reservation.getPlaces().add(reservationPlace);
    }

    /** Also updates the times in reservation_places, which prevent_double_booking checks. */
    public void setTimes(Reservation reservation, LocalDateTime startsAt, LocalDateTime endsAt) {
        reservation.setStartsAt(startsAt);
        reservation.setEndsAt(endsAt);
        for (ReservationPlace reservationPlace : reservation.getPlaces()) {
            reservationPlace.setStartsAt(startsAt);
            reservationPlace.setEndsAt(endsAt);
        }
    }
}
