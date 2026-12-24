-- Protect financial (fines) and queue (reservations) history from accidental cascading deletes.

ALTER TABLE fines
    DROP CONSTRAINT IF EXISTS fk_fines_borrow_record;

ALTER TABLE fines
    ADD CONSTRAINT fk_fines_borrow_record
        FOREIGN KEY (borrow_record_id)
        REFERENCES borrow_records(id)
        ON DELETE RESTRICT;

ALTER TABLE fines
    DROP CONSTRAINT IF EXISTS fk_fines_user;

ALTER TABLE fines
    ADD CONSTRAINT fk_fines_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT;

ALTER TABLE reservations
    DROP CONSTRAINT IF EXISTS fk_reservations_book;

ALTER TABLE reservations
    ADD CONSTRAINT fk_reservations_book
        FOREIGN KEY (book_id)
        REFERENCES books(id)
        ON DELETE RESTRICT;
