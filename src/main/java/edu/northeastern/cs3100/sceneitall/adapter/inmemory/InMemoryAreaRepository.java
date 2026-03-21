package edu.northeastern.cs3100.sceneitall.adapter.inmemory;

import edu.northeastern.cs3100.sceneitall.domain.model.Area;
import edu.northeastern.cs3100.sceneitall.domain.port.AreaRepository;

import java.util.*;

/**
 * In-memory area repository, pre-populated with a realistic home layout.
 */
public class InMemoryAreaRepository implements AreaRepository {

    private final Map<String, Area> areas = new LinkedHashMap<>();

    public InMemoryAreaRepository() {
        populateDefaultHome();
    }

    private void populateDefaultHome() {
        // Top-level areas
        var home = new Area("home", "Home");
        var downstairs = new Area("downstairs", "Downstairs", "home");
        var upstairs = new Area("upstairs", "Upstairs", "home");

        home.addChildAreaId("downstairs");
        home.addChildAreaId("upstairs");

        // Downstairs rooms
        var livingRoom = new Area("living-room", "Living Room", "downstairs");
        livingRoom.addDeviceId("lr-light-1");
        livingRoom.addDeviceId("lr-light-2");
        livingRoom.addDeviceId("lr-light-3");
        livingRoom.addDeviceId("lr-fan-1");
        livingRoom.addDeviceId("lr-shade-1");
        livingRoom.addDeviceId("lr-shade-2");

        var kitchen = new Area("kitchen", "Kitchen", "downstairs");
        kitchen.addDeviceId("kt-light-1");
        kitchen.addDeviceId("kt-light-2");

        var porch = new Area("porch", "Porch", "downstairs");
        porch.addDeviceId("po-light-1");

        downstairs.addChildAreaId("living-room");
        downstairs.addChildAreaId("kitchen");
        downstairs.addChildAreaId("porch");

        // Upstairs rooms
        var bedroom = new Area("bedroom", "Bedroom", "upstairs");
        bedroom.addDeviceId("br-light-1");
        bedroom.addDeviceId("br-light-2");
        bedroom.addDeviceId("br-fan-1");
        bedroom.addDeviceId("br-shade-1");

        var office = new Area("office", "Office", "upstairs");
        office.addDeviceId("of-light-1");
        office.addDeviceId("of-light-2");
        office.addDeviceId("of-shade-1");

        upstairs.addChildAreaId("bedroom");
        upstairs.addChildAreaId("office");

        for (var area : List.of(home, downstairs, upstairs, livingRoom, kitchen, porch, bedroom, office)) {
            areas.put(area.getId(), area);
        }
    }

    @Override
    public List<Area> findAll() {
        return List.copyOf(areas.values());
    }

    @Override
    public Optional<Area> findById(String id) {
        return Optional.ofNullable(areas.get(id));
    }

    @Override
    public List<Area> findRootAreas() {
        return areas.values().stream()
                .filter(a -> a.getParentId() == null)
                .toList();
    }

    @Override
    public Area save(Area area) {
        areas.put(area.getId(), area);
        return area;
    }

    @Override
    public void delete(String id) {
        areas.remove(id);
    }
}
