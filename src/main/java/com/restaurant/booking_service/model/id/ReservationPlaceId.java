package com.restaurant.booking_service.model.id;

/** Primary key of {@link com.restaurant.booking_service.model.entity.ReservationPlace}: the reservation's id and the place's id. */
public record ReservationPlaceId(Integer reservation, Integer place) {
}
