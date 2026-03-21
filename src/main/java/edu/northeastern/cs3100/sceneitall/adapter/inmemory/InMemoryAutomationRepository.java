package edu.northeastern.cs3100.sceneitall.adapter.inmemory;

import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.port.AutomationRepository;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.*;

/**
 * In-memory automation repository, pre-populated with sample rules.
 */
public class InMemoryAutomationRepository implements AutomationRepository {

    private final Map<String, AutomationRule> rules = new LinkedHashMap<>();

    public InMemoryAutomationRepository() {
        populateDefaultRules();
    }

    private void populateDefaultRules() {
        rules.put("rule-1", new AutomationRule(
                "rule-1",
                "Evening Lights",
                new Trigger.SunsetTrigger(Duration.ofMinutes(-15)),
                new AutomationAction.ActivateScene("movie-night", "living-room", false)
        ));

        rules.put("rule-2", new AutomationRule(
                "rule-2",
                "Goodnight",
                new Trigger.TimeTrigger(LocalTime.of(23, 0), Set.of(DayOfWeek.values())),
                new AutomationAction.ActivateScene("nighttime", "home", true)
        ));

        rules.put("rule-3", new AutomationRule(
                "rule-3",
                "Welcome Home",
                new Trigger.GeofenceTrigger(Trigger.GeofenceTrigger.GeofenceEvent.ARRIVE),
                new AutomationAction.ActivateScene("good-morning", null, false)
        ));

        var awayRule = new AutomationRule(
                "rule-4",
                "Away Mode",
                new Trigger.GeofenceTrigger(Trigger.GeofenceTrigger.GeofenceEvent.LEAVE),
                new AutomationAction.TurnOffArea("home")
        );
        awayRule.setEnabled(false);
        rules.put("rule-4", awayRule);
    }

    @Override
    public List<AutomationRule> findAll() {
        return List.copyOf(rules.values());
    }

    @Override
    public Optional<AutomationRule> findById(String id) {
        return Optional.ofNullable(rules.get(id));
    }

    @Override
    public AutomationRule save(AutomationRule rule) {
        rules.put(rule.getId(), rule);
        return rule;
    }

    @Override
    public void delete(String id) {
        rules.remove(id);
    }
}
