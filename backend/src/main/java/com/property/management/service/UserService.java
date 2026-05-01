package com.property.management.service;

import com.property.management.dto.*;
import com.property.management.entity.Owner;
import com.property.management.entity.Staff;
import com.property.management.entity.User;
import com.property.management.repository.OwnerRepository;
import com.property.management.repository.StaffRepository;
import com.property.management.repository.UserRepository;
import com.property.management.security.JwtTokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OwnerRepository ownerRepository;

    @Autowired
    private StaffRepository staffRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Transactional
    public JwtResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );
        
        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtTokenUtil.generateToken((org.springframework.security.core.userdetails.User) authentication.getPrincipal());
        
        User user = userRepository.findByUsername(request.getUsername())
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        return new JwtResponse(jwt, user.getId(), user.getUsername(), user.getRole().name());
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already exists");
        }
        
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new RuntimeException("Phone already exists");
        }
        
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setRole(request.getRole());
        user.setStatus(1);
        
        User savedUser = userRepository.save(user);
        
        if (request.getRole() == User.Role.OWNER) {
            Owner owner = new Owner();
            owner.setUser(savedUser);
            owner.setRoomNumber(request.getRoomNumber());
            owner.setFloor(request.getFloor());
            owner.setBuilding(request.getBuilding());
            ownerRepository.save(owner);
        } else if (request.getRole() == User.Role.STAFF) {
            Staff staff = new Staff();
            staff.setUser(savedUser);
            staff.setDepartment(request.getDepartment());
            staff.setPosition(request.getPosition());
            staffRepository.save(staff);
        }
        
        return convertToUserResponse(savedUser);
    }

    public UserResponse getCurrentUser(String username) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("User not found"));
        return convertToUserResponse(user);
    }

    public UserResponse getCurrentUserWithRole(String username) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("User not found"));
        return convertToUserResponse(user);
    }

    private UserResponse convertToUserResponse(User user) {
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setRealName(user.getRealName());
        response.setPhone(user.getPhone());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole());
        response.setStatus(user.getStatus());
        response.setCreatedAt(user.getCreatedAt());
        
        if (user.getRole() == User.Role.OWNER) {
            Optional<Owner> ownerOpt = ownerRepository.findByUserId(user.getId());
            if (ownerOpt.isPresent()) {
                Owner owner = ownerOpt.get();
                UserResponse.OwnerInfo ownerInfo = new UserResponse.OwnerInfo();
                ownerInfo.setId(owner.getId());
                ownerInfo.setRoomNumber(owner.getRoomNumber());
                ownerInfo.setFloor(owner.getFloor());
                ownerInfo.setBuilding(owner.getBuilding());
                ownerInfo.setBalance(owner.getBalance());
                response.setOwnerInfo(ownerInfo);
            }
        } else if (user.getRole() == User.Role.STAFF) {
            Optional<Staff> staffOpt = staffRepository.findByUserId(user.getId());
            if (staffOpt.isPresent()) {
                Staff staff = staffOpt.get();
                UserResponse.StaffInfo staffInfo = new UserResponse.StaffInfo();
                staffInfo.setId(staff.getId());
                staffInfo.setDepartment(staff.getDepartment());
                staffInfo.setPosition(staff.getPosition());
                response.setStaffInfo(staffInfo);
            }
        }
        
        return response;
    }
}
