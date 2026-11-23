package hospital.auth;

public enum Role {
    ADMINISTRATOR("Administrator"),
    RECEPTIONIST("Receptionist"),
    DOCTOR("Doctor");

    private final String databaseValue;

    Role(String databaseValue) {
        this.databaseValue = databaseValue;
    }

    public static Role fromDatabase(String value) {
        for (Role role : values()) {
            if (role.databaseValue.equals(value)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown account role.");
    }

    @Override
    public String toString() {
        return databaseValue;
    }
}
