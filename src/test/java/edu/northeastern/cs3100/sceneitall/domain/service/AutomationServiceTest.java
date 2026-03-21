package edu.northeastern.cs3100.sceneitall.domain.service;

import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryAutomationRepository;
import edu.northeastern.cs3100.sceneitall.domain.model.AutomationAction;
import edu.northeastern.cs3100.sceneitall.domain.model.AutomationRule;
import edu.northeastern.cs3100.sceneitall.domain.model.LightState;
import edu.northeastern.cs3100.sceneitall.domain.model.Trigger;
import edu.northeastern.cs3100.sceneitall.domain.port.AutomationRepository;
import edu.northeastern.cs3100.sceneitall.domain.port.LocationProvider;
import edu.northeastern.cs3100.sceneitall.domain.port.TimeProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AutomationServiceTest {

    private AutomationRepository repository;
    private StubTimeProvider timeProvider;
    private StubLocationProvider locationProvider;
    private AutomationService service;

    @BeforeEach
    void setUp() {
        // Use a fresh empty repository
        repository = new InMemoryAutomationRepository() {
            {
                // Clear default rules
                findAll().forEach(r -> delete(r.getId()));
            }
        };
        timeProvider = new StubTimeProvider();
        locationProvider = new StubLocationProvider();
        service = new AutomationService(repository, timeProvider, locationProvider);
    }

    // --- CRUD Tests ---

    @Test
    void createRule_addsToRepository() {
        AutomationRule rule = new AutomationRule("test-1", "Test Rule",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.TurnOffArea("living-room"));

        AutomationRule created = service.createRule(rule);

        assertThat(created.getId()).isEqualTo("test-1");
        assertThat(service.getAllRules()).hasSize(1);
        assertThat(service.getRule("test-1")).isPresent();
    }

    @Test
    void createRule_nullRule_throws() {
        assertThatThrownBy(() -> service.createRule(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void updateRule_modifiesExistingRule() {
        AutomationRule rule = new AutomationRule("test-1", "Original",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.TurnOffArea("home"));
        service.createRule(rule);

        AutomationRule updated = new AutomationRule("test-1", "Updated",
                Trigger.SunriseTrigger.atSunrise(),
                new AutomationAction.TurnOffArea("bedroom"));
        service.updateRule(updated);

        AutomationRule result = service.getRule("test-1").orElseThrow();
        assertThat(result.getName()).isEqualTo("Updated");
    }

    @Test
    void updateRule_nonexistent_throws() {
        AutomationRule rule = new AutomationRule("nonexistent", "Ghost",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.TurnOffArea("home"));

        assertThatThrownBy(() -> service.updateRule(rule))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void deleteRule_removesFromRepository() {
        AutomationRule rule = new AutomationRule("test-1", "Doomed",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.TurnOffArea("home"));
        service.createRule(rule);

        service.deleteRule("test-1");

        assertThat(service.getAllRules()).isEmpty();
        assertThat(service.getRule("test-1")).isEmpty();
    }

    @Test
    void deleteRule_nonexistent_throws() {
        assertThatThrownBy(() -> service.deleteRule("nonexistent"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void toggleRule_disablesEnabledRule() {
        AutomationRule rule = new AutomationRule("test-1", "Toggleable",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.TurnOffArea("home"));
        service.createRule(rule);

        service.toggleRule("test-1", false);

        AutomationRule result = service.getRule("test-1").orElseThrow();
        assertThat(result.isEnabled()).isFalse();
    }

    @Test
    void toggleRule_enablesDisabledRule() {
        AutomationRule rule = new AutomationRule("test-1", "Toggleable",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.TurnOffArea("home"));
        rule.setEnabled(false);
        service.createRule(rule);

        service.toggleRule("test-1", true);

        AutomationRule result = service.getRule("test-1").orElseThrow();
        assertThat(result.isEnabled()).isTrue();
    }

    @Test
    void toggleRule_nonexistent_throws() {
        assertThatThrownBy(() -> service.toggleRule("nonexistent", true))
                .isInstanceOf(NoSuchElementException.class);
    }

    // --- Trigger Evaluation Tests ---

    @Test
    void evaluateTriggers_timeTrigger_matchesCurrentTime() {
        // Set time to Monday 18:00
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 18, 0, 0, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("time-1", "Evening",
                new Trigger.TimeTrigger(LocalTime.of(18, 0), Set.of(DayOfWeek.MONDAY)),
                new AutomationAction.TurnOffArea("home"));
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).hasSize(1);
        assertThat(triggered.get(0).getId()).isEqualTo("time-1");
    }

    @Test
    void evaluateTriggers_timeTrigger_wrongDay_doesNotMatch() {
        // Set time to Tuesday 18:00
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 24, 18, 0, 0, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("time-1", "Monday Only",
                new Trigger.TimeTrigger(LocalTime.of(18, 0), Set.of(DayOfWeek.MONDAY)),
                new AutomationAction.TurnOffArea("home"));
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).isEmpty();
    }

    @Test
    void evaluateTriggers_timeTrigger_withinTolerance() {
        // Set time to Monday 18:00:30 (30 seconds off from 18:00)
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 18, 0, 30, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("time-1", "Evening",
                new Trigger.TimeTrigger(LocalTime.of(18, 0), Set.of(DayOfWeek.MONDAY)),
                new AutomationAction.TurnOffArea("home"));
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).hasSize(1);
    }

    @Test
    void evaluateTriggers_timeTrigger_outsideTolerance() {
        // Set time to Monday 18:02 (2 minutes off)
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 18, 2, 0, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("time-1", "Evening",
                new Trigger.TimeTrigger(LocalTime.of(18, 0), Set.of(DayOfWeek.MONDAY)),
                new AutomationAction.TurnOffArea("home"));
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).isEmpty();
    }

    @Test
    void evaluateTriggers_sunsetTrigger_matchesAtSunset() {
        // Sunset is 18:30, current time is 18:30
        timeProvider.setSunsetTime(LocalTime.of(18, 30));
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 18, 30, 0, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("sunset-1", "Sunset Lights",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.ActivateScene("evening", "living-room", false));
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).hasSize(1);
    }

    @Test
    void evaluateTriggers_sunsetTrigger_withOffset() {
        // Sunset is 18:30, offset is -15 min, effective time is 18:15
        timeProvider.setSunsetTime(LocalTime.of(18, 30));
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 18, 15, 0, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("sunset-1", "Pre-Sunset",
                new Trigger.SunsetTrigger(Duration.ofMinutes(-15)),
                new AutomationAction.TurnOffArea("home"));
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).hasSize(1);
    }

    @Test
    void evaluateTriggers_sunriseTrigger_matchesAtSunrise() {
        timeProvider.setSunriseTime(LocalTime.of(6, 30));
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 6, 30, 0, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("sunrise-1", "Morning",
                Trigger.SunriseTrigger.atSunrise(),
                new AutomationAction.ActivateScene("morning", null, false));
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).hasSize(1);
    }

    @Test
    void evaluateTriggers_geofenceTrigger_arriveWhenHome() {
        locationProvider.setUserHome(true);
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 12, 0, 0, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("geo-1", "Welcome Home",
                new Trigger.GeofenceTrigger(Trigger.GeofenceTrigger.GeofenceEvent.ARRIVE),
                new AutomationAction.ActivateScene("welcome", null, false));
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).hasSize(1);
    }

    @Test
    void evaluateTriggers_geofenceTrigger_arriveWhenAway_doesNotMatch() {
        locationProvider.setUserHome(false);
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 12, 0, 0, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("geo-1", "Welcome Home",
                new Trigger.GeofenceTrigger(Trigger.GeofenceTrigger.GeofenceEvent.ARRIVE),
                new AutomationAction.ActivateScene("welcome", null, false));
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).isEmpty();
    }

    @Test
    void evaluateTriggers_geofenceTrigger_leaveWhenAway() {
        locationProvider.setUserHome(false);
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 12, 0, 0, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("geo-2", "Away Mode",
                new Trigger.GeofenceTrigger(Trigger.GeofenceTrigger.GeofenceEvent.LEAVE),
                new AutomationAction.TurnOffArea("home"));
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).hasSize(1);
    }

    @Test
    void evaluateTriggers_disabledRule_skipped() {
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 18, 0, 0, 0, ZoneId.systemDefault()));

        AutomationRule rule = new AutomationRule("disabled-1", "Disabled",
                new Trigger.TimeTrigger(LocalTime.of(18, 0), Set.of(DayOfWeek.MONDAY)),
                new AutomationAction.TurnOffArea("home"));
        rule.setEnabled(false);
        service.createRule(rule);

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).isEmpty();
    }

    @Test
    void evaluateTriggers_multipleRules_returnsOnlyMatching() {
        timeProvider.setNow(ZonedDateTime.of(2026, 3, 23, 18, 0, 0, 0, ZoneId.systemDefault()));
        timeProvider.setSunsetTime(LocalTime.of(18, 30));
        locationProvider.setUserHome(true);

        // Rule 1: matches (correct time and day)
        service.createRule(new AutomationRule("r1", "Match",
                new Trigger.TimeTrigger(LocalTime.of(18, 0), Set.of(DayOfWeek.MONDAY)),
                new AutomationAction.TurnOffArea("home")));

        // Rule 2: does not match (wrong time)
        service.createRule(new AutomationRule("r2", "No Match",
                new Trigger.TimeTrigger(LocalTime.of(22, 0), Set.of(DayOfWeek.MONDAY)),
                new AutomationAction.TurnOffArea("home")));

        // Rule 3: matches (geofence arrive, user home)
        service.createRule(new AutomationRule("r3", "Geo Match",
                new Trigger.GeofenceTrigger(Trigger.GeofenceTrigger.GeofenceEvent.ARRIVE),
                new AutomationAction.ActivateScene("welcome", null, false)));

        List<AutomationRule> triggered = service.evaluateTriggers();
        assertThat(triggered).hasSize(2);
        assertThat(triggered).extracting(AutomationRule::getId)
                .containsExactlyInAnyOrder("r1", "r3");
    }

    // --- Stub implementations ---

    static class StubTimeProvider implements TimeProvider {
        private ZonedDateTime now = ZonedDateTime.now();
        private LocalTime sunriseTime = LocalTime.of(6, 30);
        private LocalTime sunsetTime = LocalTime.of(18, 30);

        void setNow(ZonedDateTime now) { this.now = now; }
        void setSunriseTime(LocalTime time) { this.sunriseTime = time; }
        void setSunsetTime(LocalTime time) { this.sunsetTime = time; }

        @Override
        public Instant now() { return now.toInstant(); }

        @Override
        public ZonedDateTime zonedNow(ZoneId zone) { return now; }

        @Override
        public LocalTime sunrise(LocalDate date, double latitude, double longitude) {
            return sunriseTime;
        }

        @Override
        public LocalTime sunset(LocalDate date, double latitude, double longitude) {
            return sunsetTime;
        }
    }

    static class StubLocationProvider implements LocationProvider {
        private boolean userHome = true;

        void setUserHome(boolean home) { this.userHome = home; }

        @Override
        public boolean isUserHome() { return userHome; }

        @Override
        public double homeLatitude() { return 42.3601; }

        @Override
        public double homeLongitude() { return -71.0589; }
    }
}
