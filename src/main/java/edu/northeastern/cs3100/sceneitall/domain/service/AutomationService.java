package edu.northeastern.cs3100.sceneitall.domain.service;

import edu.northeastern.cs3100.sceneitall.domain.model.AutomationRule;
import edu.northeastern.cs3100.sceneitall.domain.port.AutomationRepository;
import edu.northeastern.cs3100.sceneitall.domain.port.LocationProvider;
import edu.northeastern.cs3100.sceneitall.domain.port.TimeProvider;

import java.util.List;
import java.util.Optional;

/**
 * Service for automation rule CRUD and trigger evaluation.
 */
public class AutomationService {

    private final AutomationRepository automationRepository;
    private final TimeProvider timeProvider;
    private final LocationProvider locationProvider;

    public AutomationService(AutomationRepository automationRepository,
                             TimeProvider timeProvider,
                             LocationProvider locationProvider) {
        this.automationRepository = automationRepository;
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
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    public AutomationRule updateRule(AutomationRule rule) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    public void deleteRule(String id) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    public void toggleRule(String id, boolean enabled) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    /** Evaluate all enabled rules against current conditions. */
    public List<AutomationRule> evaluateTriggers() {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }
}
