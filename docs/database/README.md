# Booking database

PostgreSQL design for the booking service: branches, their rooms and tables, customers, and reservations. [schema.sql](schema.sql) is the same design as runnable SQL.

## Rooms and tables share one table

The task lists `tables` and `rooms` separately. This design puts both in `places`, with a `type` column, because customers can book a mix of them:

- **One reservation can hold any mix.** For example, a party of 25 can take a room for 20 and a table for 5.
- **One search finds every free room and table**, so the app can suggest combinations that fit the party.
- **One rule stops double bookings** for both.

Two separate tables would also work, but each would need its own linking table and its own rule. Speed doesn't favour either: with roughly 250,000 booked rooms and tables, both took about the same time. The downside of sharing is that a room-only column, such as a price, would be empty for tables.

## ERD

```mermaid
erDiagram
    branches ||--o{ opening_hours : "is open during"
    branches ||--o{ closed_dates : "is closed on"
    customers ||--o{ reservations : makes
    branches ||--o{ reservations : receives
    branches ||--o{ places : has
    reservations ||--o{ reservation_places : holds
    places ||--o{ reservation_places : "reserved in"

    branches {
        integer id PK
        varchar(100) name UK
        varchar(255) address "optional"
        varchar(20) phone "optional"
        boolean is_active
        timestamp created_at
        timestamp updated_at
    }
    opening_hours {
        integer id PK
        integer branch_id FK
        integer day_of_week "1 = Monday"
        time opens_at
        time closes_at
        timestamp created_at
        timestamp updated_at
    }
    closed_dates {
        integer id PK
        integer branch_id FK
        date closed_on
        varchar(255) reason "optional"
        timestamp created_at
        timestamp updated_at
    }
    places {
        integer id PK
        integer branch_id FK
        place_type type "ROOM or TABLE"
        varchar(100) name
        integer capacity
        boolean is_active
        timestamp created_at
        timestamp updated_at
    }
    customers {
        integer id PK
        varchar(100) name
        varchar(20) phone UK
        varchar(255) email "optional"
        timestamp created_at
        timestamp updated_at
    }
    reservations {
        integer id PK
        uuid request_id UK
        integer branch_id FK
        integer customer_id FK
        integer party_size
        timestamp starts_at
        timestamp ends_at
        reservation_status status "PENDING, CONFIRMED, ..."
        varchar(255) status_reason "optional"
        timestamp cancelled_at "optional"
        cancelled_by_type cancelled_by "optional"
        text notes "optional"
        timestamp created_at
        timestamp updated_at
    }
    reservation_places {
        integer reservation_id PK, FK
        integer place_id PK, FK
        timestamp starts_at FK
        timestamp ends_at FK
    }
```

The same diagram as an image: [erd.png](erd.png).

## Tables

| Table | What it holds |
|---|---|
| `branches` | Restaurant locations |
| `places` | Private rooms and dining tables in a branch |
| `customers` | People who make reservations, shared by all branches |
| `reservations` | One booking, by one customer, at one branch |
| `reservation_places` | Which rooms and tables each reservation holds |
| `opening_hours` | Weekly opening times of each branch |
| `closed_dates` | Dates a branch is closed, such as public holidays |

Columns are `NOT NULL` unless marked optional. PostgreSQL generates every `id` and fills in `created_at` and `updated_at` when a row is added. After that, the service has to set `updated_at` on each change.

### Enum types

Columns with a fixed list of values use a PostgreSQL enum type, which refuses any other value with error `22P02`.

| Type | Values | Used by |
|---|---|---|
| `place_type` | `ROOM`, `TABLE` | `places.type` |
| `reservation_status` | See [Reservation status](#reservation-status) | `reservations.status` |
| `cancelled_by_type` | `CUSTOMER`, `RESTAURANT` | `reservations.cancelled_by` |

`ALTER TYPE` can add or rename a value later, but it can't remove one.

In the JPA entities, these fields need both `@Enumerated(EnumType.STRING)` and `@JdbcTypeCode(SqlTypes.NAMED_ENUM)`. Without the second one, Hibernate can't save to an enum column, and with `ddl-auto=update` it changes the column to `varchar(255)` when the application starts. In JPQL queries, pass enum values as parameters, because a value written in the query itself fails.

### `branches`

| Column | Type | Key | Notes |
|---|---|---|---|
| `id` | `integer` | PK | Use the same number as the instance's `BRANCH_ID` setting |
| `name` | `varchar(100)` | Unique | |
| `address` | `varchar(255)` | | Optional |
| `phone` | `varchar(20)` | | Optional |
| `is_active` | `boolean` | | Default `true`. `false` means it isn't taking bookings |
| `created_at`, `updated_at` | `timestamp` | | |

### `places`

Everything a customer can book: private rooms and dining tables. A room is always booked whole.

| Column | Type | Key | Notes |
|---|---|---|---|
| `id` | `integer` | PK | |
| `branch_id` | `integer` | FK → `branches.id` | |
| `type` | `place_type` | | `ROOM` or `TABLE` |
| `name` | `varchar(100)` | | Room name or table number, such as `VIP 1` or `A3`. Unique within the branch and type |
| `capacity` | `integer` | | Most guests it can hold. Above 0 |
| `is_active` | `boolean` | | Default `true`. `false` means it can't be booked |
| `created_at`, `updated_at` | `timestamp` | | |

### `customers`

| Column | Type | Key | Notes |
|---|---|---|---|
| `id` | `integer` | PK | |
| `name` | `varchar(100)` | | |
| `phone` | `varchar(20)` | Unique | Identifies the customer. Always save it in the same format, with the country code |
| `email` | `varchar(255)` | | Optional |
| `created_at`, `updated_at` | `timestamp` | | |

### `reservations`

The rooms and tables a reservation holds are in `reservation_places`.

| Column | Type | Key | Notes |
|---|---|---|---|
| `id` | `integer` | PK | |
| `request_id` | `uuid` | Unique | Made by the client. See [Preventing duplicate bookings](#preventing-duplicate-bookings) |
| `branch_id` | `integer` | FK → `branches.id` | |
| `customer_id` | `integer` | FK → `customers.id` | |
| `party_size` | `integer` | | Number of guests. Above 0 |
| `starts_at` | `timestamp` | | When the guests arrive |
| `ends_at` | `timestamp` | | Later than `starts_at`. See [End time](#end-time) |
| `status` | `reservation_status` | | Default `PENDING`. See [Reservation status](#reservation-status) |
| `status_reason` | `varchar(255)` | | Optional. Why it was rejected or cancelled |
| `cancelled_at` | `timestamp` | | Optional. When it was cancelled |
| `cancelled_by` | `cancelled_by_type` | | Optional. `CUSTOMER` or `RESTAURANT` |
| `notes` | `text` | | Optional. Special requests |
| `created_at`, `updated_at` | `timestamp` | | |

#### End time

The customer gives only the arrival time, and the service sets `ends_at` to 2 hours later. It's stored because people book in advance: it tells PostgreSQL that a table booked for 18:00 is free again at 20:00, but not at 19:00. The status can't do that, because it only changes on the day.

Staff can change it on the day. If guests stay late, PostgreSQL refuses a later `ends_at` when someone else has booked the place, so staff move that reservation to another place first.

#### Reservation status

| Status | Meaning |
|---|---|
| `PENDING` | The customer has asked for a booking, and the restaurant hasn't answered yet |
| `CONFIRMED` | The restaurant accepted it |
| `REJECTED` | The restaurant turned it down |
| `SEATED` | The guests have arrived |
| `COMPLETED` | The guests have finished and left |
| `CANCELLED` | The customer or the restaurant called it off |
| `NO_SHOW` | The guests never came |

### `reservation_places`

One row for each room or table a reservation holds, so a large group can take several.

| Column | Type | Key | Notes |
|---|---|---|---|
| `reservation_id` | `integer` | PK, FK → `reservations.id` | |
| `place_id` | `integer` | PK, FK → `places.id` | |
| `starts_at` | `timestamp` | FK → `reservations.starts_at` | Always equal to the reservation's. See [Preventing double bookings](#preventing-double-bookings) |
| `ends_at` | `timestamp` | FK → `reservations.ends_at` | Always equal to the reservation's |

The primary key is the two IDs together. `reservation_id`, `starts_at` and `ends_at` together are one foreign key.

### `opening_hours`

One row for each opening period, so a branch can have separate lunch and dinner hours. A branch is closed on a day with no rows.

| Column | Type | Key | Notes |
|---|---|---|---|
| `id` | `integer` | PK | |
| `branch_id` | `integer` | FK → `branches.id` | |
| `day_of_week` | `integer` | | 1 (Monday) to 7 (Sunday) |
| `opens_at` | `time` | | Unique within the branch and day |
| `closes_at` | `time` | | Earlier than `opens_at` means it closes after midnight |
| `created_at`, `updated_at` | `timestamp` | | |

### `closed_dates`

| Column | Type | Key | Notes |
|---|---|---|---|
| `id` | `integer` | PK | |
| `branch_id` | `integer` | FK → `branches.id` | |
| `closed_on` | `date` | | Unique within the branch |
| `reason` | `varchar(255)` | | Optional |
| `created_at`, `updated_at` | `timestamp` | | |

## Relationships

| From | To | Type | Foreign key |
|---|---|---|---|
| `branches` | `places` | One to many | `places.branch_id` |
| `branches` | `reservations` | One to many | `reservations.branch_id` |
| `branches` | `opening_hours` | One to many | `opening_hours.branch_id` |
| `branches` | `closed_dates` | One to many | `closed_dates.branch_id` |
| `customers` | `reservations` | One to many | `reservations.customer_id` |
| `reservations` | `places` | Many to many | Through `reservation_places` |

Deleting a reservation also deletes its `reservation_places` rows. Nothing else is deleted automatically. PostgreSQL refuses to delete a branch, place or customer that is still in use. To retire a branch or place, set `is_active` to `false`.

## Preventing double bookings

PostgreSQL refuses a reservation that overlaps another one for the same room or table, even when two servers save at the same moment. One booking can start exactly when another ends.

The trigger in [prevent_double_booking.sql](../../src/main/resources/db/functions/prevent_double_booking.sql) does this. It locks the place, so other bookings for it wait, and then looks for one that overlaps. It checks the times in `reservation_places`, so they must always match the reservation's. `ReservationService.setTimes` changes both.

The refused reservation gets PostgreSQL error `23P01`. If two reservations save several of the same places at the same moment, one can get `40P01` (deadlock) instead, and the service should try that one again.

## Preventing duplicate bookings

A booking can be saved even though the reply never arrives, for example when a gRPC deadline passes. When the customer tries again, they could end up with two bookings.

`request_id` prevents this. The client makes a new UUID for each new booking and sends the same one when it retries. PostgreSQL then refuses the second booking with error `23505` on `reservations_request_id_key`, and the service returns the reservation that already has that `request_id`.

## Rules the service must check

The schema doesn't enforce these:

1. A reservation has at least one place, and is saved together with its places in one transaction. Otherwise, when one place is taken, part of the booking would still be saved.
2. The places belong to the reservation's branch.
3. The party fits in the reserved places combined.
4. The booking isn't in the past, the branch is open at that time, and the branch and places are active.
5. Setting a reservation to `REJECTED`, `CANCELLED` or `NO_SHOW` also deletes its `reservation_places` rows. Otherwise its places stay blocked.
6. Setting a reservation to `COMPLETED` before its end time also sets `ends_at` to the current time. Otherwise its places stay blocked until the original end time.
7. Cancelling a reservation also fills in `cancelled_at` and `cancelled_by`.

## Assumptions

- **One shared database.** `run.sh` starts central and every branch with the same `DB_*` settings. If each branch gets its own database instead, generated IDs from different branches will clash when central combines them, so the `id` columns would need a different design.
- **One time zone.** `timestamp` doesn't store a time zone. If branches are in different ones, use `timestamptz`.
- **Two hours per booking**, unless staff change it. If branches need different lengths, add a column for it to `branches`.
- **Bookings only.** Staff accounts, payments and menus aren't covered.

## Creating the tables

Hibernate creates the tables from the model classes when the application starts. After the first start, load the double-booking function once into each database:

```bash
psql -h localhost -U postgres -d booking_db -f src/main/resources/db/functions/prevent_double_booking.sql
```

**Until you do, nothing prevents double bookings**, and the application shows no error.

You don't need to run `schema.sql`. It's the reference design, and the tables Hibernate creates differ from it mainly in three ways:

- The enum types are named after the Java enums: `placetype`, `reservationstatus` and `cancelledby`.
- The trigger replaces the constraint `reservation_places_no_overlap`, and `ReservationService.setTimes` replaces the foreign key on the times.
- The Java classes fill in the default values, not PostgreSQL. A row added with plain SQL has to include `created_at`, `updated_at`, `is_active` and `status`.
