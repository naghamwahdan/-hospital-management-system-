package hospital.auth;

import java.util.EnumSet;

import static hospital.auth.Role.*;

public enum Permission {
    MANAGE_USERS,
    READ_DEPARTMENTS(ADMINISTRATOR, RECEPTIONIST),
    MANAGE_DEPARTMENTS,
    READ_DOCTORS(ADMINISTRATOR, RECEPTIONIST),
    MANAGE_DOCTORS,
    READ_PATIENTS(ADMINISTRATOR, RECEPTIONIST, DOCTOR),
    WRITE_PATIENTS(ADMINISTRATOR, RECEPTIONIST),
    DELETE_PATIENTS,
    READ_APPOINTMENTS(ADMINISTRATOR, RECEPTIONIST, DOCTOR),
    WRITE_APPOINTMENTS(ADMINISTRATOR, RECEPTIONIST),
    DELETE_APPOINTMENTS,
    READ_MEDICAL_RECORDS(ADMINISTRATOR, DOCTOR),
    WRITE_MEDICAL_RECORDS(ADMINISTRATOR, DOCTOR),
    DELETE_MEDICAL_RECORDS;

    private final EnumSet<Role> roles;

    Permission(Role first, Role... others) {
        roles = EnumSet.of(first, others);
    }

    Permission() {
        this(ADMINISTRATOR);
    }

    public boolean allows(Role role) {
        return roles.contains(role);
    }
}
