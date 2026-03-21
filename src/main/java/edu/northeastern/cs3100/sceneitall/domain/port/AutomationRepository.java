package edu.northeastern.cs3100.sceneitall.domain.port;

import edu.northeastern.cs3100.sceneitall.domain.model.AutomationRule;

import java.util.List;
import java.util.Optional;

/**
 * Port for persisting and loading AutomationRules.
 */
public interface AutomationRepository {

    List<AutomationRule> findAll();

    Optional<AutomationRule> findById(String id);

    AutomationRule save(AutomationRule rule);

    void delete(String id);
}
