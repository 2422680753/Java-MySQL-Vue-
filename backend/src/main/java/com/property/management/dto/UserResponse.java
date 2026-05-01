package com.property.management.dto;

import com.property.management.entity.User;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserResponse {
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private String email;
    private User.Role role;
    private Integer status;
    private LocalDateTime createdAt;

    private OwnerInfo ownerInfo;
    private StaffInfo staffInfo;

    @Data
    public static class OwnerInfo {
        private Long id;
        private String roomNumber;
        private Integer floor;
        private String building;
        private java.math.BigDecimal balance;
    }

    @Data
    public static class StaffInfo {
        private Long id;
        private String department;
        private String position;
    }
}
