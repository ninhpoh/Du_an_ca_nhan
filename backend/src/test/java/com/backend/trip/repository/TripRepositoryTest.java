package com.backend.trip.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.backend.trip.entity.Trip;
import com.backend.trip.entity.TripMember;
import com.backend.user.entity.AppUser;
import com.backend.user.repository.AppUserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TripRepositoryTest {

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private TripMemberRepository tripMemberRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Test
    void shouldSaveTripAndTripMemberOwnerAndQueryByUserId() {
        AppUser owner = new AppUser();
        owner.setFullName("Trip Owner");
        owner.setEmail("owner@example.com");
        owner.setPasswordHash("$2a$10$hashedpassword");
        owner.setStatus("ACTIVE");
        AppUser savedOwner = appUserRepository.saveAndFlush(owner);

        Trip trip = new Trip();
        trip.setUserId(savedOwner.getId());
        trip.setName("Đà Nẵng 3N2Đ");
        trip.setOrigin("Hà Nội");
        trip.setStartDate(LocalDate.of(2026, 12, 30));
        trip.setEndDate(LocalDate.of(2027, 1, 1));
        trip.setBudget(new BigDecimal("15000000.00"));
        trip.setCurrency("VND");
        trip.setNumberOfPeople(2);
        trip.setTravelStyle("Ẩm thực, Biển");
        trip.setStatus("DRAFT");
        Trip savedTrip = tripRepository.saveAndFlush(trip);

        TripMember member = new TripMember();
        member.setTripId(savedTrip.getId());
        member.setUserId(savedOwner.getId());
        member.setRole("OWNER");
        TripMember savedMember = tripMemberRepository.saveAndFlush(member);

        assertThat(savedTrip.getId()).isNotNull();
        assertThat(savedTrip.getCreatedAt()).isNotNull();
        assertThat(savedTrip.getUpdatedAt()).isNotNull();
        assertThat(savedMember.getId()).isNotNull();
        assertThat(savedMember.getJoinedAt()).isNotNull();
        assertThat(savedMember.getRole()).isEqualTo("OWNER");

        Page<Trip> page = tripRepository.findByUserIdOrderByCreatedAtDesc(
                savedOwner.getId(),
                PageRequest.of(0, 10)
        );
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().getFirst().getName()).isEqualTo("Đà Nẵng 3N2Đ");
    }
}

