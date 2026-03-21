package edu.northeastern.cs3100.sceneitall.domain.model;

import java.util.Objects;

/**
 * An automation rule: when a Trigger fires, perform an Action.
 * Optional description for human-readable display.
 */
public final class AutomationRule {

    private final String id;
    private String name;
    private Trigger trigger;
    private AutomationAction action;
    private boolean enabled;

    public AutomationRule(String id, String name, Trigger trigger, AutomationAction action) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.trigger = Objects.requireNonNull(trigger);
        this.action = Objects.requireNonNull(action);
        this.enabled = true;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = Objects.requireNonNull(name); }
    public Trigger getTrigger() { return trigger; }
    public void setTrigger(Trigger trigger) { this.trigger = Objects.requireNonNull(trigger); }
    public AutomationAction getAction() { return action; }
    public void setAction(AutomationAction action) { this.action = Objects.requireNonNull(action); }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    /**
     * Returns a human-readable description of this rule.
     * Example: "At sunset, activate 'Evening' in Living Room"
     */
    public String describe() {
        String triggerDesc = switch (trigger) {
            case Trigger.TimeTrigger t -> "At %s on %s".formatted(t.time(), t.days());
            case Trigger.SunsetTrigger t -> t.offset().isZero() ? "At sunset" : "At sunset %+d min".formatted(t.offset().toMinutes());
            case Trigger.SunriseTrigger t -> t.offset().isZero() ? "At sunrise" : "At sunrise %+d min".formatted(t.offset().toMinutes());
            case Trigger.GeofenceTrigger t -> switch (t.event()) {
                case ARRIVE -> "When arriving home";
                case LEAVE -> "When leaving home";
            };
        };
        String actionDesc = switch (action) {
            case AutomationAction.ActivateScene a -> "activate scene %s".formatted(a.sceneId());
            case AutomationAction.ControlDevice a -> "control device %s".formatted(a.deviceId());
            case AutomationAction.TurnOffArea a -> "turn off area %s".formatted(a.areaId());
        };
        return "%s, %s".formatted(triggerDesc, actionDesc);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof AutomationRule r && id.equals(r.id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }

    @Override
    public String toString() {
        return "AutomationRule[%s, %s, enabled=%s]".formatted(id, name, enabled);
    }
}
