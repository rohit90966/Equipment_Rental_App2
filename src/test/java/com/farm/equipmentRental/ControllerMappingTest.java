package com.farm.equipmentRental;

import com.farm.equipmentRental.controller.AppUserController;
import com.farm.equipmentRental.controller.BookingController;
import com.farm.equipmentRental.controller.EquipmentController;
import com.farm.equipmentRental.controller.ReviewController;
import com.farm.equipmentRental.dto.*;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.entity.enums.EquipmentCategory;
import com.farm.equipmentRental.entity.enums.EquipmentStatus;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.GlobalExceptionHandler;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.service.AppUserService;
import com.farm.equipmentRental.service.BookingService;
import com.farm.equipmentRental.service.CurrentUserService;
import com.farm.equipmentRental.service.EquipmentService;
import com.farm.equipmentRental.service.ReviewService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = {
                AppUserController.class,
                EquipmentController.class,
                BookingController.class,
                ReviewController.class
        },
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.REGEX,
                pattern = "com\\.farm\\.equipmentRental\\.(config\\.SecurityConfig|security\\..*)"
        )
)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class ControllerMappingTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AppUserService appUserService;

    @MockitoBean
    private EquipmentService equipmentService;

    @MockitoBean
    private BookingService bookingService;

    @MockitoBean
    private ReviewService reviewService;

    @MockitoBean
    private CurrentUserService currentUserService;

    /** Stub currentUserService to return an ADMIN user by default for all tests.
     *  This prevents NullPointerException / auth-check failures in AppUserController
     *  which calls currentUserService.getCurrentUser() before delegating to the service. */
    @BeforeEach
    void stubCurrentUser() {
        User adminUser = new User();
        adminUser.setId(1L);
        adminUser.setEmail("admin@terra.com");
        adminUser.setRole(UserRole.ADMIN);
        when(currentUserService.getCurrentUser()).thenReturn(adminUser);
    }

    // --- User Endpoint Tests ---

    @Test
    void registerUser_Success() throws Exception {
        UserRegistrationRequest request = UserRegistrationRequest.builder()
                .fullName("Sunil Kumar")
                .email("sunil@example.com")
                .phone("9876543210")
                .password("password123")
                .role(UserRole.FARMER)
                .build();

        UserResponse response = UserResponse.builder()
                .id(1L)
                .fullName("Sunil Kumar")
                .email("sunil@example.com")
                .role(UserRole.FARMER)
                .build();

        when(appUserService.registerUser(any())).thenReturn(response);

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.email").value("sunil@example.com"));
    }

    @Test
    void registerUser_ValidationFailure_ReturnsBadRequestWithErrors() throws Exception {
        UserRegistrationRequest invalidRequest = UserRegistrationRequest.builder()
                .fullName("")
                .email("invalid-email")
                .phone("")
                .password("123") // too short
                .build();

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors").isMap());
    }

    @Test
    void getUserById_NotFound_Returns404() throws Exception {
        when(appUserService.getUserById(999L))
                .thenThrow(new ResourceNotFoundException("User not found with id: 999"));

        mockMvc.perform(get("/api/users/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User not found with id: 999"));
    }

    // --- Equipment Endpoint Tests ---

    @Test
    void getAvailableEquipment_Success() throws Exception {
        EquipmentResponse eq1 = EquipmentResponse.builder()
                .id(10L)
                .name("Tractor 575")
                .available(true)
                .status(EquipmentStatus.AVAILABLE)
                .dailyRate(new BigDecimal("1200.00"))
                .build();

        when(equipmentService.getAvailableEquipment()).thenReturn(List.of(eq1));

        mockMvc.perform(get("/api/equipment/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10L))
                .andExpect(jsonPath("$[0].name").value("Tractor 575"));
    }

    @Test
    void getMyEquipment_Success() throws Exception {
        EquipmentResponse eq1 = EquipmentResponse.builder()
                .id(10L)
                .name("My Rotavator")
                .ownerId(1L)
                .build();

        when(equipmentService.getMyEquipment()).thenReturn(List.of(eq1));

        mockMvc.perform(get("/api/equipment/my-equipment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10L))
                .andExpect(jsonPath("$[0].name").value("My Rotavator"));
    }

    @Test
    void deleteEquipment_Success() throws Exception {
        mockMvc.perform(delete("/api/equipment/10"))
                .andExpect(status().isNoContent());
    }

    // --- Booking Endpoint Tests ---

    @Test
    void createBooking_Success() throws Exception {
        BookingCreateRequest request = BookingCreateRequest.builder()
                .equipmentId(10L)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(3))
                .build();

        BookingResponse response = BookingResponse.builder()
                .id(100L)
                .equipmentId(10L)
                .renterId(2L)
                .totalDays(3)
                .totalAmount(new BigDecimal("3600.00"))
                .status(BookingStatus.PENDING)
                .build();

        when(bookingService.createBooking(any())).thenReturn(response);

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100L))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void getMyBookings_Success() throws Exception {
        BookingResponse response = BookingResponse.builder()
                .id(100L)
                .equipmentId(10L)
                .renterId(2L)
                .status(BookingStatus.PENDING)
                .build();

        when(bookingService.getMyBookings()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/bookings/my-bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(100L));
    }

    @Test
    void cancelBooking_Success() throws Exception {
        BookingResponse response = BookingResponse.builder()
                .id(100L)
                .status(BookingStatus.CANCELLED)
                .build();

        when(bookingService.cancelBooking(100L)).thenReturn(response);

        mockMvc.perform(put("/api/bookings/100/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    // --- Review Endpoint Tests ---

    @Test
    void createReview_Success() throws Exception {
        ReviewCreateRequest request = ReviewCreateRequest.builder()
                .bookingId(100L)
                .rating(5)
                .comment("Great tractor")
                .build();

        ReviewResponse response = ReviewResponse.builder()
                .id(1L)
                .bookingId(100L)
                .rating(5)
                .comment("Great tractor")
                .build();

        when(reviewService.createReview(any())).thenReturn(response);

        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.rating").value(5));
    }
}
