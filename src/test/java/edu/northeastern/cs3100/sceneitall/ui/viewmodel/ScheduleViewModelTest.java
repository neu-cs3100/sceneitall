package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryAutomationRepository;
import edu.northeastern.cs3100.sceneitall.domain.model.AutomationAction;
import edu.northeastern.cs3100.sceneitall.domain.model.AutomationRule;
import edu.northeastern.cs3100.sceneitall.domain.model.Trigger;
import edu.northeastern.cs3100.sceneitall.domain.port.AutomationRepository;
import edu.northeastern.cs3100.sceneitall.domain.port.LocationProvider;
import edu.northeastern.cs3100.sceneitall.domain.port.TimeProvider;
import edu.northeastern.cs3100.sceneitall.domain.service.AutomationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduleViewModelTest {

    private AutomationRepository repository;
    private AutomationService service;
    private ScheduleViewModel viewModel;

    @BeforeEach
    void setUp() {
        repository = new EmptyInMemoryAutomationRepository();
        TimeProvider timeProvider = new FixedTimeProvider();
        LocationProvider locationProvider = new FixedLocationProvider();
        service = new AutomationService(repository, timeProvider, locationProvider);
        viewModel = new ScheduleViewModel(service);
    }

    @Test
    void initialState_emptyRepository_emptyRulesList() {
        assertThat(viewModel.getRules()).isEmpty();
        assertThat(viewModel.getStatusMessage()).isEmpty();
    }

    @Test
    void refresh_loadsRulesFromService() {
        // Add a rule directly to the repository
        repository.save(new AutomationRule("r1", "Test Rule",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.TurnOffArea("home")));

        viewModel.refresh();

        assertThat(viewModel.getRules()).hasSize(1);
        assertThat(viewModel.getRules().get(0).getName()).isEqualTo("Test Rule");
    }

    @Test
    void addRule_addsAndRefreshes() {
        AutomationRule rule = new AutomationRule("r1", "New Rule",
                new Trigger.TimeTrigger(LocalTime.of(20, 0), Set.of(DayOfWeek.FRIDAY)),
                new AutomationAction.TurnOffArea("bedroom"));

        viewModel.addRule(rule);

        assertThat(viewModel.getRules()).hasSize(1);
        assertThat(viewModel.getStatusMessage()).isEqualTo("Rule created");
    }

    @Test
    void deleteRule_removesAndRefreshes() {
        repository.save(new AutomationRule("r1", "Doomed",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.TurnOffArea("home")));
        viewModel.refresh();

        viewModel.deleteRule("r1");

        assertThat(viewModel.getRules()).isEmpty();
        assertThat(viewModel.getStatusMessage()).isEqualTo("Rule deleted");
    }

    @Test
    void deleteRule_nonexistent_setsErrorMessage() {
        viewModel.deleteRule("nonexistent");

        assertThat(viewModel.getStatusMessage()).startsWith("Error deleting rule:");
    }

    @Test
    void toggleRule_disablesRule() {
        AutomationRule rule = new AutomationRule("r1", "Toggleable",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.TurnOffArea("home"));
        repository.save(rule);
        viewModel.refresh();

        viewModel.toggleRule("r1", false);

        assertThat(viewModel.getRules().get(0).isEnabled()).isFalse();
        assertThat(viewModel.getStatusMessage()).isEqualTo("Rule disabled");
    }

    @Test
    void toggleRule_enablesRule() {
        AutomationRule rule = new AutomationRule("r1", "Toggleable",
                Trigger.SunsetTrigger.atSunset(),
                new AutomationAction.TurnOffArea("home"));
        rule.setEnabled(false);
        repository.save(rule);
        viewModel.refresh();

        viewModel.toggleRule("r1", true);

        assertThat(viewModel.getRules().get(0).isEnabled()).isTrue();
        assertThat(viewModel.getStatusMessage()).isEqualTo("Rule enabled");
    }

    @Test
    void toggleRule_nonexistent_setsErrorMessage() {
        viewModel.toggleRule("nonexistent", true);

        assertThat(viewModel.getStatusMessage()).startsWith("Error toggling rule:");
    }

    @Test
    void statusMessageProperty_bindable() {
        assertThat(viewModel.statusMessageProperty()).isNotNull();
        assertThat(viewModel.statusMessageProperty().get()).isEmpty();
    }

    // --- Helper implementations ---

    static class EmptyInMemoryAutomationRepository extends InMemoryAutomationRepository {
        EmptyInMemoryAutomationRepository() {
            super();
            findAll().forEach(r -> delete(r.getId()));
        }
    }

    static class FixedTimeProvider implements TimeProvider {
        @Override
        public Instant now() { return Instant.now(); }

        @Override
        public ZonedDateTime zonedNow(ZoneId zone) { return ZonedDateTime.now(zone); }

        @Override
        public LocalTime sunrise(LocalDate date, double latitude, double longitude) {
            return LocalTime.of(6, 30);
        }

        @Override
        public LocalTime sunset(LocalDate date, double latitude, double longitude) {
            return LocalTime.of(18, 30);
        }
    }

    static class FixedLocationProvider implements LocationProvider {
        @Override
        public boolean isUserHome() { return true; }

        @Override
        public double homeLatitude() { return 42.3601; }

        @Override
        public double homeLongitude() { return -71.0589; }
    }
}
