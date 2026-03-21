package edu.northeastern.cs3100.sceneitall.domain.service;

import edu.northeastern.cs3100.sceneitall.domain.model.AutomationRule;
import edu.northeastern.cs3100.sceneitall.domain.model.Trigger;
import edu.northeastern.cs3100.sceneitall.domain.port.AutomationRepository;
import edu.northeastern.cs3100.sceneitall.domain.port.LocationProvider;
import edu.northeastern.cs3100.sceneitall.domain.port.TimeProvider;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

/**
 * Service for automation rule CRUD and trigger evaluation.
 */
public class AutomationService {

    private final AutomationRepository automationRepository;
    private final TimeProvider timeProvider;
    private final LocationProvider locationProvider;

    /** Tolerance window for time-based trigger matching (in seconds). */
    private static final long TIME_TOLERANCE_SECONDS = 60;

    public AutomationService(AutomationRepository automationRepository,
                             TimeProvider timeProvider,
                             LocationProvider locationProvider) {
        this.automationRepository = Objects.requireNonNull(automationRepository);
        this.timeProvider = timeProvider;
        this.locationProvider = locationProvider;
    }

    public List<AutomationRule> getAllRules() {
        return automationRepository.findAll();
    }

    public Optional<AutomationRule> getRule(String id) {
        return automationRepository.findById(id);
    }

    public AutomationRule createRule(AutomationRule rule) {
        Objects.requireNonNull(rule, "Rule must not be null");
        return automationRepository.save(rule);
    }

    public AutomationRule updateRule(AutomationRule rule) {
        Objects.requireNonNull(rule, "Rule must not be null");
        automationRepository.findById(rule.getId())
                .orElseThrow(() -> new NoSuchElementException("Rule not found: " + rule.getId()));
        return automationRepository.save(rule);
    }

    public void deleteRule(String id) {
        Objects.requireNonNull(id, "Rule id must not be null");
        automationRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Rule not found: " + id));
        automationRepository.delete(id);
    }

    public void toggleRule(String id, boolean enabled) {
        Objects.requireNonNull(id, "Rule id must not be null");
        AutomationRule rule = automationRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Rule not found: " + id));
        rule.setEnabled(enabled);
        automationRepository.save(rule);
    }

    /**
     * Evaluate all enabled rules against current conditions.
     * Returns the list of rules whose triggers match right now.
     */
    public List<AutomationRule> evaluateTriggers() {
        List<AutomationRule> triggered = new ArrayList<>();
        ZoneId zone = ZoneId.systemDefault();
        LocalTime now = timeProvider.zonedNow(zone).toLocalTime();
        LocalDate today = timeProvider.zonedNow(zone).toLocalDate();
        var dayOfWeek = timeProvider.zonedNow(zone).getDayOfWeek();

        for (AutomationRule rule : automationRepository.findAll()) {
            if (!rule.isEnabled()) {
                continue;
            }
            if (matchesTrigger(rule.getTrigger(), now, today, dayOfWeek)) {
                triggered.add(rule);
            }
        }
        return triggered;
    }

    private boolean matchesTrigger(Trigger trigger, LocalTime now, LocalDate today,
                                   java.time.DayOfWeek dayOfWeek) {
        return switch (trigger) {
            case Trigger.TimeTrigger t -> {
                if (!t.days().contains(dayOfWeek)) {
                    yield false;
                }
                yield isWithinTolerance(now, t.time());
            }
            case Trigger.SunsetTrigger t -> {
                LocalTime sunset = timeProvider.sunset(today,
                        locationProvider.homeLatitude(), locationProvider.homeLongitude());
                LocalTime effectiveTime = sunset.plus(t.offset());
                yield isWithinTolerance(now, effectiveTime);
            }
            case Trigger.SunriseTrigger t -> {
                LocalTime sunrise = timeProvider.sunrise(today,
                        locationProvider.homeLatitude(), locationProvider.homeLongitude());
                LocalTime effectiveTime = sunrise.plus(t.offset());
                yield isWithinTolerance(now, effectiveTime);
            }
            case Trigger.GeofenceTrigger t -> switch (t.event()) {
                case ARRIVE -> locationProvider.isUserHome();
                case LEAVE -> !locationProvider.isUserHome();
            };
        };
    }

    private boolean isWithinTolerance(LocalTime now, LocalTime target) {
        long diffSeconds = Math.abs(now.toSecondOfDay() - target.toSecondOfDay());
        // Handle midnight wrap-around
        if (diffSeconds > 43200) { // more than 12 hours
            diffSeconds = 86400 - diffSeconds;
        }
        return diffSeconds <= TIME_TOLERANCE_SECONDS;
    }
}
