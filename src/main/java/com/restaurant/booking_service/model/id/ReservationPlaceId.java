package com.restaurant.booking_service.model;

/** Primary key of {@link ReservationPlace}: the reservation's id and the place's id. */
public record ReservationPlaceId(Integer reservation, Integer place) {
}
