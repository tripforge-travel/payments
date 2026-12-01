create table charges (
    id              uuid primary key,
    booking_id      varchar(64)    not null,
    customer_id     varchar(64)    not null,
    amount          numeric(12, 2) not null,
    currency        varchar(3)     not null,
    status          varchar(24)    not null,
    refunded_amount numeric(12, 2) not null,
    provider_ref    varchar(64),
    decline_code    varchar(64),
    failure_reason  varchar(255),
    created_at      timestamp with time zone not null,
    updated_at      timestamp with time zone not null
);

create index idx_charges_booking on charges (booking_id);

create table refunds (
    id           uuid primary key,
    charge_id    uuid           not null references charges (id),
    amount       numeric(12, 2) not null,
    currency     varchar(3)     not null,
    status       varchar(16)    not null,
    provider_ref varchar(64),
    reason       varchar(255),
    created_at   timestamp with time zone not null
);

create index idx_refunds_charge on refunds (charge_id);
