package hospital.auth;

import java.time.LocalDateTime;

public record UserAccount(int id, String username, String fullName, Role role,
                          boolean active, LocalDateTime createdAt, Integer doctorId) {}
