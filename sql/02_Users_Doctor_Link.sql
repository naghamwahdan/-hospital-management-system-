USE HospitalDB;

-- One login per doctor. Existing unlinked Doctor accounts must be linked
-- by an administrator before they can sign in.
ALTER TABLE Users
    ADD COLUMN DoctorID INT NULL,
    ADD CONSTRAINT uq_users_doctor UNIQUE (DoctorID),
    ADD CONSTRAINT fk_users_doctor FOREIGN KEY (DoctorID)
        REFERENCES Doctor(DoctorID) ON UPDATE CASCADE ON DELETE RESTRICT;
