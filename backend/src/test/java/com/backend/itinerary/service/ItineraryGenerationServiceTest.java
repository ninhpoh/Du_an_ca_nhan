package com.backend.itinerary.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.ai.client.AiItineraryClient;
import com.backend.ai.dto.AiItineraryPayload;
import com.backend.ai.dto.AiTripContext;
import com.backend.common.exception.AiSchemaValidationException;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.itinerary.dto.ConfirmItineraryRequest;
import com.backend.itinerary.dto.GenerateItineraryRequest;
import com.backend.itinerary.dto.ItineraryPreviewDto;
import com.backend.itinerary.dto.ItineraryResponseDto;
import com.backend.itinerary.entity.Activity;
import com.backend.itinerary.entity.Itinerary;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.entity.ItineraryVersion;
import com.backend.itinerary.repository.ActivityRepository;
import com.backend.itinerary.repository.ItineraryDayRepository;
import com.backend.itinerary.repository.ItineraryRepository;
import com.backend.itinerary.repository.ItineraryVersionRepository;
import com.backend.place.entity.Place;
import com.backend.place.service.PlacePersistenceService;
import com.backend.place.service.PlaceVerificationService;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripRepository;
import com.backend.user.repository.UserPreferenceRepository;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class ItineraryGenerationServiceTest {

    @Mock
    private TripRepository tripRepository;
    @Mock
    private DestinationRepository destinationRepository;
    @Mock
    private UserPreferenceRepository userPreferenceRepository;
    @Mock
    private AiItineraryClient aiItineraryClient;
    @Mock
    private PlaceVerificationService placeVerificationService;
    @Mock
    private PlacePersistenceService placePersistenceService;
    @Mock
    private ItineraryRepository itineraryRepository;
    @Mock
    private ItineraryDayRepository itineraryDayRepository;
    @Mock
    private ActivityRepository activityRepository;
    @Mock
    private ItineraryVersionRepository itineraryVersionRepository;

    private ItineraryGenerationService service;

    @BeforeEach
    void setUp() {
        service = new ItineraryGenerationService(
                tripRepository,
                destinationRepository,
                userPreferenceRepository,
                aiItineraryClient,
                new AiPayloadValidator(),
                placeVerificationService,
                placePersistenceService,
                itineraryRepository,
                itineraryDayRepository,
                activityRepository,
                itineraryVersionRepository,
                new DailyScheduleBuilder(new DailyScheduleValidator()),
                JsonMapper.builder().findAndAddModules().build()
        );
    }

    private Trip sampleTrip() {
        Trip trip = new Trip();
        trip.setId(100L);
        trip.setUserId(42L);
        trip.setDestinationId(5L);
        trip.setName("Đà Nẵng 2N1Đ");
        trip.setStartDate(LocalDate.of(2026, 12, 20));
        trip.setEndDate(LocalDate.of(2026, 12, 21));
        trip.setBudget(new BigDecimal("5000000.00"));
        trip.setCurrency("VND");
        trip.setNumberOfPeople(2);
        trip.setTravelStyle("Nghỉ dưỡng");
        trip.setStatus("DRAFT");
        return trip;
    }

    private Destination sampleDestination() {
        Destination destination = new Destination();
        destination.setId(5L);
        destination.setName("Đà Nẵng");
        return destination;
    }

    private AiItineraryPayload.AiActivity activity(
            String title,
            String location,
            Double lat,
            Double lng,
            String start,
            String end,
            String cost
    ) {
        return new AiItineraryPayload.AiActivity(
                title,
                "Mô tả " + title,
                location,
                lat,
                lng,
                LocalTime.parse(start),
                LocalTime.parse(end),
                new BigDecimal(cost),
                null
        );
    }

    private AiItineraryPayload validPayload() {
        return new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(
                        1,
                        LocalDate.of(2026, 12, 20),
                        "Trung tâm Đà Nẵng",
                        List.of(
                                activity("Ăn sáng mì Quảng", "Quán Mì Quảng Bà Mua",
                                        16.0678, 108.2208, "08:00", "09:00", "500000"),
                                activity("Dạo biển Mỹ Khê", "Bãi biển Mỹ Khê",
                                        null, null, "16:00", "17:30", "0")
                        )
                ),
                new AiItineraryPayload.AiDay(
                        2,
                        LocalDate.of(2026, 12, 21),
                        "Bán đảo Sơn Trà",
                        List.of(
                                activity("Chùa Linh Ứng", "Chùa Linh Ứng Bãi Bụt",
                                        16.1002, 108.2776, "08:00", "10:00", "300000")
                        )
                )
        ));
    }

    private void stubTripAndDestination() {
        when(tripRepository.findById(100L)).thenReturn(Optional.of(sampleTrip()));
        lenient().when(destinationRepository.findById(5L)).thenReturn(Optional.of(sampleDestination()));
        lenient().when(userPreferenceRepository.findByUser_Id(42L)).thenReturn(Optional.empty());
    }

    @Test
    void shouldGeneratePreviewWithTotalEstimatedCostAndVerifiedFlags() {
        stubTripAndDestination();
        when(aiItineraryClient.generateItinerary(any(AiTripContext.class))).thenReturn(validPayload());
        when(placeVerificationService.verifyPlace(any(), eq("Đà Nẵng"))).thenReturn(true, false, false);

        ItineraryPreviewDto preview = service.generatePreview(
                100L,
                42L,
                new GenerateItineraryRequest(false, true, "  Ưu tiên quán ăn địa phương\u0000  ")
        );

        assertThat(preview.tripId()).isEqualTo(100L);
        assertThat(preview.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("800000"));
        assertThat(preview.currency()).isEqualTo("VND");
        assertThat(preview.isEstimated()).isTrue();
        assertThat(preview.budgetExceeded()).isFalse();
        assertThat(preview.hardBudget()).isTrue();
        assertThat(preview.days()).hasSize(2);
        assertThat(preview.days().getFirst().activities()).hasSize(2);
        assertThat(preview.days().getFirst().activities().get(0).verified()).isTrue();
        assertThat(preview.days().getFirst().activities().get(1).verified()).isFalse();
        assertThat(preview.days().get(1).activities().getFirst().verified()).isFalse();

        ArgumentCaptor<AiTripContext> contextCaptor = ArgumentCaptor.forClass(AiTripContext.class);
        verify(aiItineraryClient).generateItinerary(contextCaptor.capture());
        AiTripContext context = contextCaptor.getValue();
        assertThat(context.destinationName()).isEqualTo("Đà Nẵng");
        assertThat(context.startDate()).isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(context.endDate()).isEqualTo(LocalDate.of(2026, 12, 21));
        assertThat(context.budget()).isEqualByComparingTo(new BigDecimal("5000000.00"));
        assertThat(context.currency()).isEqualTo("VND");
        assertThat(context.numberOfPeople()).isEqualTo(2);
        assertThat(context.travelStyle()).isEqualTo("Nghỉ dưỡng");
        assertThat(context.hardBudget()).isTrue();
        assertThat(context.timezone()).isEqualTo("Asia/Ho_Chi_Minh");
        assertThat(context.additionalNotes()).isEqualTo("Ưu tiên quán ăn địa phương");
    }

    @Test
    void shouldThrowErr006WhenActivityEndTimeIsNotAfterStartTime() {
        stubTripAndDestination();
        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity("Hoạt động lỗi", "Đà Nẵng", null, null, "09:00", "09:00", "100000")
                )),
                new AiItineraryPayload.AiDay(2, LocalDate.of(2026, 12, 21), "Ngày 2", List.of(
                        activity("Hoạt động 2", "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(payload);

        assertThatThrownBy(() -> service.generatePreview(100L, 42L, new GenerateItineraryRequest(null, true, null)))
                .isInstanceOf(AiSchemaValidationException.class)
                .satisfies(ex -> {
                    AiSchemaValidationException schemaEx = (AiSchemaValidationException) ex;
                    assertThat(schemaEx.getErrorCode()).isEqualTo("ERR-006");
                    assertThat(schemaEx.getDetails()).isNotEmpty();
                });

        verify(placeVerificationService, never()).verifyPlace(any(), any());
    }

    @Test
    void shouldThrowErr006WhenActivitiesOverlap() {
        stubTripAndDestination();
        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity("Hoạt động A", "Đà Nẵng", null, null, "08:00", "09:30", "100000"),
                        activity("Hoạt động B", "Đà Nẵng", null, null, "09:00", "10:00", "100000")
                )),
                new AiItineraryPayload.AiDay(2, LocalDate.of(2026, 12, 21), "Ngày 2", List.of(
                        activity("Hoạt động C", "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(payload);

        assertThatThrownBy(() -> service.generatePreview(100L, 42L, new GenerateItineraryRequest(null, true, null)))
                .isInstanceOf(AiSchemaValidationException.class)
                .satisfies(ex -> assertThat(((AiSchemaValidationException) ex).getDetails())
                        .anyMatch(detail -> detail.issue().contains("BR-006")));
    }

    @Test
    void shouldThrowErr006WhenDayCountDoesNotMatchTripRange() {
        stubTripAndDestination();
        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity("Hoạt động A", "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(payload);

        assertThatThrownBy(() -> service.generatePreview(100L, 42L, new GenerateItineraryRequest(null, true, null)))
                .isInstanceOf(AiSchemaValidationException.class)
                .satisfies(ex -> assertThat(((AiSchemaValidationException) ex).getErrorCode())
                        .isEqualTo("ERR-006"));
    }

    @Test
    void shouldSetBudgetExceededWhenTotalEstimatedCostExceedsTripBudget() {
        stubTripAndDestination();
        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity("Hoạt động A", "Đà Nẵng", null, null, "08:00", "09:00", "4000000")
                )),
                new AiItineraryPayload.AiDay(2, LocalDate.of(2026, 12, 21), "Ngày 2", List.of(
                        activity("Hoạt động B", "Đà Nẵng", null, null, "08:00", "09:00", "2000000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(payload);
        when(placeVerificationService.verifyPlace(any(), eq("Đà Nẵng"))).thenReturn(false);

        ItineraryPreviewDto preview = service.generatePreview(
                100L,
                42L,
                new GenerateItineraryRequest(null, null, null)
        );

        assertThat(preview.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("6000000"));
        assertThat(preview.budgetExceeded()).isTrue();
        assertThat(preview.hardBudget()).isTrue();
        assertThat(preview.isEstimated()).isTrue();
    }

    @Test
    void shouldThrowForbiddenWhenUserIsNotTripOwner() {
        Trip foreignTrip = sampleTrip();
        foreignTrip.setUserId(99L);
        when(tripRepository.findById(100L)).thenReturn(Optional.of(foreignTrip));

        assertThatThrownBy(() -> service.generatePreview(100L, 42L, new GenerateItineraryRequest(null, true, null)))
                .isInstanceOf(ForbiddenException.class);

        verify(aiItineraryClient, never()).generateItinerary(any());
    }

    @Test
    void shouldThrowNotFoundWhenTripDoesNotExist() {
        when(tripRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.generatePreview(999L, 42L, new GenerateItineraryRequest(null, true, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldConfirmAndPersistItineraryDaysActivitiesAndVersionInOneTransaction() {
        when(tripRepository.findById(100L)).thenReturn(Optional.of(sampleTrip()));
        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(sampleTrip()));
        lenient().when(destinationRepository.findById(5L)).thenReturn(Optional.of(sampleDestination()));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.empty());
        when(placePersistenceService.findExistingVerifiedPlace(eq(5L), any())).thenReturn(Optional.empty());
        when(placePersistenceService.verifyCandidate(eq("Đà Nẵng"), any()))
                .thenAnswer(invocation -> {
                    PlacePersistenceService.AiPlaceCandidate cand = invocation.getArgument(1);
                    boolean verified = "Quán Mì Quảng Bà Mua".equals(cand.name());
                    return new PlacePersistenceService.VerifiedPlaceCandidate(
                            cand.name(), cand.category(), cand.address(),
                            cand.latitude(), cand.longitude(), cand.estimatedCost(),
                            verified, verified
                    );
                });
        AtomicLong placeIdSeq = new AtomicLong(901L);
        when(placePersistenceService.persistVerifiedCandidate(eq(5L), any()))
                .thenAnswer(invocation -> {
                    PlacePersistenceService.VerifiedPlaceCandidate cand = invocation.getArgument(1);
                    Place p = new Place();
                    p.setId(placeIdSeq.getAndIncrement());
                    p.setDestinationId(5L);
                    p.setName(cand.normalizedName());
                    p.setIsVerified(cand.verified());
                    return p;
                });
        when(itineraryRepository.save(any(Itinerary.class))).thenAnswer(invocation -> {
            Itinerary itinerary = invocation.getArgument(0);
            itinerary.setId(500L);
            return itinerary;
        });
        AtomicLong dayId = new AtomicLong(501L);
        when(itineraryDayRepository.save(any(ItineraryDay.class))).thenAnswer(invocation -> {
            ItineraryDay day = invocation.getArgument(0);
            day.setId(dayId.getAndIncrement());
            return day;
        });
        AtomicLong activityId = new AtomicLong(601L);
        when(activityRepository.save(any(Activity.class))).thenAnswer(invocation -> {
            Activity activity = invocation.getArgument(0);
            activity.setId(activityId.getAndIncrement());
            return activity;
        });
        when(itineraryVersionRepository.save(any(ItineraryVersion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ItineraryResponseDto response = service.confirmGeneratedItinerary(
                100L,
                42L,
                new ConfirmItineraryRequest(validPayload())
        );

        verify(placePersistenceService, times(3)).verifyCandidate(eq("Đà Nẵng"), any());
        verify(placePersistenceService, times(3)).persistVerifiedCandidate(eq(5L), any());
        verify(tripRepository, times(1)).findByIdForUpdate(100L);
        verify(itineraryRepository, times(1)).findByTripId(100L);

        ArgumentCaptor<Itinerary> itineraryCaptor = ArgumentCaptor.forClass(Itinerary.class);
        verify(itineraryRepository).save(itineraryCaptor.capture());
        Itinerary persistedItinerary = itineraryCaptor.getValue();
        assertThat(persistedItinerary.getTripId()).isEqualTo(100L);
        assertThat(persistedItinerary.getCurrentVersion()).isEqualTo(1);
        assertThat(persistedItinerary.getStatus()).isEqualTo("ACTIVE");
        assertThat(persistedItinerary.getTotalEstimatedCost()).isEqualByComparingTo(new BigDecimal("800000"));

        ArgumentCaptor<ItineraryDay> dayCaptor = ArgumentCaptor.forClass(ItineraryDay.class);
        verify(itineraryDayRepository, times(2)).save(dayCaptor.capture());
        assertThat(dayCaptor.getAllValues()).extracting(ItineraryDay::getDayNumber).containsExactly(1, 2);
        assertThat(dayCaptor.getAllValues().getFirst().getItineraryId()).isEqualTo(500L);
        assertThat(dayCaptor.getAllValues().getFirst().getDate()).isEqualTo(LocalDate.of(2026, 12, 20));

        ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);
        verify(activityRepository, times(3)).save(activityCaptor.capture());
        Activity firstActivity = activityCaptor.getAllValues().getFirst();
        assertThat(firstActivity.getItineraryDayId()).isEqualTo(501L);
        assertThat(firstActivity.getPlaceId()).isEqualTo(901L);
        assertThat(firstActivity.getTitle()).isEqualTo("Ăn sáng mì Quảng");
        assertThat(firstActivity.getStartTime()).isEqualTo(LocalDateTime.of(2026, 12, 20, 8, 0));
        assertThat(firstActivity.getEndTime()).isEqualTo(LocalDateTime.of(2026, 12, 20, 9, 0));
        assertThat(firstActivity.getEstimatedCost()).isEqualByComparingTo(new BigDecimal("500000"));
        assertThat(firstActivity.getStatus()).isEqualTo("PLANNED");
        assertThat(firstActivity.getNotes()).contains("Quán Mì Quảng Bà Mua");

        ArgumentCaptor<ItineraryVersion> versionCaptor = ArgumentCaptor.forClass(ItineraryVersion.class);
        verify(itineraryVersionRepository).save(versionCaptor.capture());
        ItineraryVersion version = versionCaptor.getValue();
        assertThat(version.getItineraryId()).isEqualTo(500L);
        assertThat(version.getVersionNumber()).isEqualTo(1);
        assertThat(version.getChangeSummary()).isEqualTo("AI generated itinerary");
        assertThat(version.getCreatedBy()).isEqualTo(42L);
        assertThat(version.getSnapshot()).contains("Ăn sáng mì Quảng");

        assertThat(response.itineraryId()).isEqualTo(500L);
        assertThat(response.tripId()).isEqualTo(100L);
        assertThat(response.versionNumber()).isEqualTo(1);
        assertThat(response.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("800000"));
        assertThat(response.days()).hasSize(2);
        assertThat(response.days().getFirst().activities()).hasSize(2);
        assertThat(response.days().getFirst().activities().get(0).placeId()).isEqualTo(901L);
        assertThat(response.days().getFirst().activities().get(0).isVerified()).isTrue();
        assertThat(response.days().getFirst().activities().get(1).placeId()).isEqualTo(902L);
        assertThat(response.days().getFirst().activities().get(1).isVerified()).isFalse();
    }

    @Test
    void shouldIncrementVersionAndReplaceDaysWhenConfirmingExistingItinerary() {
        when(tripRepository.findById(100L)).thenReturn(Optional.of(sampleTrip()));
        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(sampleTrip()));
        Itinerary existing = new Itinerary();
        existing.setId(500L);
        existing.setTripId(100L);
        existing.setCurrentVersion(1);
        existing.setStatus("ACTIVE");
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(existing));
        when(itineraryRepository.save(any(Itinerary.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(itineraryDayRepository.save(any(ItineraryDay.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(activityRepository.save(any(Activity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(itineraryVersionRepository.save(any(ItineraryVersion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ItineraryResponseDto response = service.confirmGeneratedItinerary(
                100L,
                42L,
                new ConfirmItineraryRequest(validPayload())
        );

        InOrder inOrder = inOrder(itineraryDayRepository);
        inOrder.verify(itineraryDayRepository).deleteByItineraryId(500L);
        inOrder.verify(itineraryDayRepository).flush();
        inOrder.verify(itineraryDayRepository, times(2)).save(any(ItineraryDay.class));
        assertThat(response.versionNumber()).isEqualTo(2);
        assertThat(existing.getCurrentVersion()).isEqualTo(2);

        ArgumentCaptor<ItineraryVersion> versionCaptor = ArgumentCaptor.forClass(ItineraryVersion.class);
        verify(itineraryVersionRepository).save(versionCaptor.capture());
        assertThat(versionCaptor.getValue().getVersionNumber()).isEqualTo(2);
    }

    @Test
    void shouldRejectConfirmWhenCallerIsNotOwnerAndSaveNothing() {
        Trip foreignTrip = sampleTrip();
        foreignTrip.setUserId(99L);
        when(tripRepository.findById(100L)).thenReturn(Optional.of(foreignTrip));

        assertThatThrownBy(() -> service.confirmGeneratedItinerary(
                100L,
                42L,
                new ConfirmItineraryRequest(validPayload())
        )).isInstanceOf(ForbiddenException.class);

        verify(itineraryRepository, never()).save(any());
        verify(itineraryDayRepository, never()).save(any());
        verify(activityRepository, never()).save(any());
        verify(itineraryVersionRepository, never()).save(any());
    }

    @Test
    void shouldRejectConfirmWithInvalidPayloadAndSaveNothing() {
        when(tripRepository.findById(100L)).thenReturn(Optional.of(sampleTrip()));
        AiItineraryPayload invalid = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity("Hoạt động lỗi", "Đà Nẵng", null, null, "10:00", "09:00", "100000")
                ))
        ));

        assertThatThrownBy(() -> service.confirmGeneratedItinerary(
                100L,
                42L,
                new ConfirmItineraryRequest(invalid)
        )).isInstanceOf(AiSchemaValidationException.class);

        verify(itineraryRepository, never()).save(any());
        verify(activityRepository, never()).save(any());
        verify(itineraryVersionRepository, never()).save(any());
    }

    @Test
    void shouldThrowErr006WhenUnsortedActivitiesOverlap() {
        stubTripAndDestination();
        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity("Hoạt động chiều", "Đà Nẵng", null, null, "14:00", "15:00", "100000"),
                        activity("Hoạt động sáng 2", "Đà Nẵng", null, null, "09:00", "11:00", "100000"),
                        activity("Hoạt động sáng 1", "Đà Nẵng", null, null, "08:00", "10:00", "100000")
                )),
                new AiItineraryPayload.AiDay(2, LocalDate.of(2026, 12, 21), "Ngày 2", List.of(
                        activity("Hoạt động ngày 2", "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(payload);

        assertThatThrownBy(() -> service.generatePreview(100L, 42L, new GenerateItineraryRequest(null, true, null)))
                .isInstanceOf(AiSchemaValidationException.class)
                .satisfies(ex -> {
                    AiSchemaValidationException schemaEx = (AiSchemaValidationException) ex;
                    assertThat(schemaEx.getErrorCode()).isEqualTo("ERR-006");
                    assertThat(schemaEx.getDetails()).anyMatch(detail -> detail.issue().contains("BR-006"));
                });
    }

    @Test
    void shouldThrowErr006WhenNestedUnsortedActivitiesOverlapOuterActivity() {
        stubTripAndDestination();
        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity("Hoạt động con 2", "Đà Nẵng", null, null, "10:30", "11:30", "50000"),
                        activity("Hoạt động con 1", "Đà Nẵng", null, null, "09:00", "10:00", "50000"),
                        activity("Hoạt động dài", "Đà Nẵng", null, null, "08:00", "12:00", "100000")
                )),
                new AiItineraryPayload.AiDay(2, LocalDate.of(2026, 12, 21), "Ngày 2", List.of(
                        activity("Hoạt động ngày 2", "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(payload);

        assertThatThrownBy(() -> service.generatePreview(100L, 42L, new GenerateItineraryRequest(null, true, null)))
                .isInstanceOf(AiSchemaValidationException.class)
                .satisfies(ex -> {
                    AiSchemaValidationException schemaEx = (AiSchemaValidationException) ex;
                    assertThat(schemaEx.getErrorCode()).isEqualTo("ERR-006");
                    assertThat(schemaEx.getDetails())
                            .filteredOn(detail -> detail.issue().contains("BR-006"))
                            .hasSize(2);
                });
    }

    @Test
    void shouldThrowErr006WhenActivityTitleExceeds200Characters() {
        stubTripAndDestination();
        String tooLongTitle = "A".repeat(201);
        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity(tooLongTitle, "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                )),
                new AiItineraryPayload.AiDay(2, LocalDate.of(2026, 12, 21), "Ngày 2", List.of(
                        activity("Hoạt động hợp lệ", "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(payload);

        assertThatThrownBy(() -> service.generatePreview(100L, 42L, new GenerateItineraryRequest(null, true, null)))
                .isInstanceOf(AiSchemaValidationException.class)
                .satisfies(ex -> {
                    AiSchemaValidationException schemaEx = (AiSchemaValidationException) ex;
                    assertThat(schemaEx.getErrorCode()).isEqualTo("ERR-006");
                    assertThat(schemaEx.getDetails()).anyMatch(detail ->
                            detail.field().equals("days[0].activities[0].title")
                                    && detail.issue().contains("ERR-006"));
                });

        verify(placeVerificationService, never()).verifyPlace(any(), any());
    }

    @Test
    void shouldAllowActivityTitleOfExactly200Characters() {
        stubTripAndDestination();
        String maxValidTitle = "  " + "A".repeat(200) + "  ";
        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity(maxValidTitle, "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                )),
                new AiItineraryPayload.AiDay(2, LocalDate.of(2026, 12, 21), "Ngày 2", List.of(
                        activity("Hoạt động hợp lệ", "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(payload);
        when(placeVerificationService.verifyPlace(any(), eq("Đà Nẵng"))).thenReturn(false);

        ItineraryPreviewDto preview = service.generatePreview(
                100L,
                42L,
                new GenerateItineraryRequest(null, true, null)
        );

        assertThat(preview.days()).hasSize(2);
    }

    @Test
    void shouldAllowSingleDayTripForPreviewAndConfirm() {
        Trip singleDayTrip = sampleTrip();
        singleDayTrip.setStartDate(LocalDate.of(2026, 12, 20));
        singleDayTrip.setEndDate(LocalDate.of(2026, 12, 20));
        when(tripRepository.findById(100L)).thenReturn(Optional.of(singleDayTrip));
        lenient().when(destinationRepository.findById(5L)).thenReturn(Optional.of(sampleDestination()));
        lenient().when(userPreferenceRepository.findByUser_Id(42L)).thenReturn(Optional.empty());

        AiItineraryPayload singleDayPayload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Trong ngày", List.of(
                        activity("Tham quan Bảo tàng Chăm", "Bảo tàng Điêu khắc Chăm",
                                16.0609, 108.2233, "09:00", "11:00", "120000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(singleDayPayload);
        when(placeVerificationService.verifyPlace(any(), eq("Đà Nẵng"))).thenReturn(true);

        ItineraryPreviewDto preview = service.generatePreview(
                100L,
                42L,
                new GenerateItineraryRequest(null, true, null)
        );
        assertThat(preview.days()).hasSize(1);
        assertThat(preview.days().getFirst().dayNumber()).isEqualTo(1);
        assertThat(preview.days().getFirst().date()).isEqualTo(LocalDate.of(2026, 12, 20));

        when(tripRepository.findById(100L)).thenReturn(Optional.of(singleDayTrip));
        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(singleDayTrip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.empty());
        when(itineraryRepository.save(any(Itinerary.class))).thenAnswer(invocation -> {
            Itinerary itinerary = invocation.getArgument(0);
            itinerary.setId(700L);
            return itinerary;
        });
        when(itineraryDayRepository.save(any(ItineraryDay.class))).thenAnswer(invocation -> {
            ItineraryDay day = invocation.getArgument(0);
            day.setId(701L);
            return day;
        });
        when(activityRepository.save(any(Activity.class))).thenAnswer(invocation -> {
            Activity act = invocation.getArgument(0);
            act.setId(702L);
            return act;
        });
        when(itineraryVersionRepository.save(any(ItineraryVersion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ItineraryResponseDto response = service.confirmGeneratedItinerary(
                100L,
                42L,
                new ConfirmItineraryRequest(singleDayPayload)
        );
        assertThat(response.versionNumber()).isEqualTo(1);
        assertThat(response.days()).hasSize(1);
        assertThat(response.days().getFirst().activities()).hasSize(1);
    }

    @Test
    void shouldThrowErr006WhenEstimatedCostIsNegative() {
        stubTripAndDestination();
        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity("Hoạt động âm tiền", "Đà Nẵng", null, null, "08:00", "09:00", "-1000")
                )),
                new AiItineraryPayload.AiDay(2, LocalDate.of(2026, 12, 21), "Ngày 2", List.of(
                        activity("Hoạt động hợp lệ", "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(payload);

        assertThatThrownBy(() -> service.generatePreview(100L, 42L, new GenerateItineraryRequest(null, true, null)))
                .isInstanceOf(AiSchemaValidationException.class)
                .satisfies(ex -> {
                    AiSchemaValidationException schemaEx = (AiSchemaValidationException) ex;
                    assertThat(schemaEx.getErrorCode()).isEqualTo("ERR-006");
                    assertThat(schemaEx.getDetails()).anyMatch(detail ->
                            detail.field().equals("days[0].activities[0].estimatedCost"));
                });
    }

    @Test
    void shouldThrowErr006WhenActivityDateIsOutsideTripRange() {
        stubTripAndDestination();
        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity("Hoạt động ngày 1", "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                )),
                new AiItineraryPayload.AiDay(2, LocalDate.of(2026, 12, 22), "Ngày lệch", List.of(
                        activity("Hoạt động ngoài khoảng", "Đà Nẵng", null, null, "08:00", "09:00", "100000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any())).thenReturn(payload);

        assertThatThrownBy(() -> service.generatePreview(100L, 42L, new GenerateItineraryRequest(null, true, null)))
                .isInstanceOf(AiSchemaValidationException.class)
                .satisfies(ex -> {
                    AiSchemaValidationException schemaEx = (AiSchemaValidationException) ex;
                    assertThat(schemaEx.getErrorCode()).isEqualTo("ERR-006");
                    assertThat(schemaEx.getDetails()).anyMatch(detail ->
                            detail.field().equals("days[1].date") && detail.issue().contains("BR-004"));
                });
    }

    @Test
    void shouldSucceedWithUnverifiedFlagsWhenPlaceVerificationReturnsFalse() {
        stubTripAndDestination();
        when(aiItineraryClient.generateItinerary(any(AiTripContext.class))).thenReturn(validPayload());
        when(placeVerificationService.verifyPlace(any(), eq("Đà Nẵng"))).thenReturn(false);

        ItineraryPreviewDto preview = service.generatePreview(
                100L,
                42L,
                new GenerateItineraryRequest(false, true, null)
        );

        assertThat(preview.isEstimated()).isTrue();
        assertThat(preview.days())
                .flatExtracting(ItineraryPreviewDto.PreviewDay::activities)
                .hasSize(3)
                .allSatisfy(act -> assertThat(act.verified()).isFalse());
    }

    @Test
    void shouldDefaultHardBudgetToTrueWhenRequestIsNullAndFlagBudgetExceeded() {
        stubTripAndDestination();
        AiItineraryPayload overBudgetPayload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(1, LocalDate.of(2026, 12, 20), "Ngày 1", List.of(
                        activity("Hoạt động đắt", "Đà Nẵng", null, null, "08:00", "10:00", "5500000")
                )),
                new AiItineraryPayload.AiDay(2, LocalDate.of(2026, 12, 21), "Ngày 2", List.of(
                        activity("Hoạt động ngày 2", "Đà Nẵng", null, null, "08:00", "10:00", "100000")
                ))
        ));
        when(aiItineraryClient.generateItinerary(any(AiTripContext.class))).thenReturn(overBudgetPayload);
        when(placeVerificationService.verifyPlace(any(), eq("Đà Nẵng"))).thenReturn(false);

        ItineraryPreviewDto preview = service.generatePreview(100L, 42L, null);

        ArgumentCaptor<AiTripContext> contextCaptor = ArgumentCaptor.forClass(AiTripContext.class);
        verify(aiItineraryClient).generateItinerary(contextCaptor.capture());
        assertThat(contextCaptor.getValue().hardBudget()).isTrue();
        assertThat(preview.hardBudget()).isTrue();
        assertThat(preview.budgetExceeded()).isTrue();
        assertThat(preview.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("5600000.00"));
    }

    @Test
    void shouldSendSanitizedAiTripContextWithNoPii() {
        stubTripAndDestination();
        when(aiItineraryClient.generateItinerary(any(AiTripContext.class))).thenReturn(validPayload());
        when(placeVerificationService.verifyPlace(any(), eq("Đà Nẵng"))).thenReturn(false);

        List<String> componentNames = Arrays.stream(AiTripContext.class.getRecordComponents())
                .map(RecordComponent::getName)
                .toList();
        assertThat(componentNames).containsExactly(
                "destinationName",
                "startDate",
                "endDate",
                "budget",
                "currency",
                "numberOfPeople",
                "travelStyle",
                "interests",
                "additionalNotes",
                "hardBudget",
                "timezone"
        );
        assertThat(componentNames).doesNotContain(
                "userId", "email", "password", "passwordHash", "fullName", "phone", "token"
        );

        service.generatePreview(
                100L,
                42L,
                new GenerateItineraryRequest(false, true, "  Ăn chay\u0007\u0000  ")
        );

        ArgumentCaptor<AiTripContext> contextCaptor = ArgumentCaptor.forClass(AiTripContext.class);
        verify(aiItineraryClient).generateItinerary(contextCaptor.capture());
        AiTripContext context = contextCaptor.getValue();
        assertThat(context.destinationName()).isEqualTo("Đà Nẵng");
        assertThat(context.additionalNotes()).isEqualTo("Ăn chay");
        assertThat(context.interests()).containsExactly("tham quan", "ẩm thực địa phương", "văn hóa");
    }
}
