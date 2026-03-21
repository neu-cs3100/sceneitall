# SceneItAll — Claude Code Project Conventions

## What This Project Is
SceneItAll is a JavaFX smarthome control application demonstrating hexagonal architecture and MVVM.
It manages Lights (switched/dimmable/RGBW), Fans (speeds 1-4), Shades (0-100%), organized into nestable Areas, with Scenes (preset device states) and Automation Rules (trigger-based actions).

## Architecture Rules (MUST FOLLOW)

### Hexagonal Boundary
- `domain/` has ZERO imports from `adapter/` or `ui/` — this is the iron rule
- `domain/model/` contains pure data classes (records, sealed interfaces)
- `domain/service/` contains business logic, depends only on `domain/port/` interfaces
- `domain/port/` contains interfaces (ports) that adapters implement
- `adapter/` contains implementations of ports — one subpackage per integration
- `config/AppConfig.java` is the composition root that wires ports to adapters

### MVVM Pattern
- ViewModels import ONLY `javafx.beans.property.*` and `javafx.collections.*` — NEVER `javafx.scene.*`
- ViewModels have NO reference to any View, Controller, or FXML class
- FXML Controllers are THIN — they wire bindings between FXML elements and ViewModel properties, nothing more
- All business logic goes through domain services, never in controllers

### Dependency Injection
- Constructor injection everywhere — no `new` for services/ports inside business code
- No singletons, no static mutable state
- `AppConfig` is the only class that calls `new` on adapters and services

## Testing Requirements
- Every ViewModel MUST have unit tests (pure Java, no UI toolkit needed)
- Every domain service MUST have unit tests
- At least one TestFX E2E test per major view
- Run `./gradlew test` — all tests MUST pass before a feature is considered done

## Accessibility Requirements (from L28)
- Every interactive FXML element MUST have `accessibleText` and `accessibleHelp`
- Every view MUST support keyboard navigation (logical tab order)
- Color is NEVER the sole indicator of state — always pair with icon/text
- Minimum 4.5:1 contrast ratio for all text
- Focus indicators must be visible in both themes

## CSS Theming
- Use CSS classes, NOT inline styles
- Support both `light-theme.css` and `dark-theme.css`
- Define colors as CSS variables in shared.css: `-fx-primary`, `-fx-secondary`, etc.
- Theme switching: swap stylesheets on the Scene object at runtime

## Code Style
- Java 21 features encouraged: records, sealed interfaces, pattern matching, switch expressions
- Prefer immutable domain objects
- Use `CompletableFuture` for async adapter calls
- Use JavaFX properties (`SimpleStringProperty`, `SimpleObjectProperty`, etc.) in ViewModels
- Use `ObservableList` (via `FXCollections.observableArrayList()`) for list-based VM state

## Project Layout
```
domain/model/     — Device, DeviceState (sealed), Area, Scene, AutomationRule, Trigger (sealed)
domain/service/   — DeviceService, SceneService, AreaService, AutomationService
domain/port/      — DeviceGatewayPort, *Repository, TimeProvider, LocationProvider
adapter/inmemory/ — Pre-populated in-memory implementations (for demo/testing)
adapter/homeassistant/ — Home Assistant REST API adapter
adapter/lutron/   — Lutron LEAP TLS adapter
ui/viewmodel/     — MVVM ViewModels with JavaFX properties
ui/view/          — FXML files
ui/controller/    — Thin FXML controllers
ui/component/     — Reusable custom JavaFX controls (DeviceCard, etc.)
config/           — AppConfig (composition root), AdapterType enum
```

## Running the App
```bash
./gradlew run                                    # Default: in-memory adapter, light theme
./gradlew run -Dsceneitall.adapter=HOME_ASSISTANT # Home Assistant
./gradlew run -Dsceneitall.theme=dark            # Dark theme
```
