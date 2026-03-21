package edu.northeastern.cs3100.sceneitall.domain.port;

import edu.northeastern.cs3100.sceneitall.domain.model.Area;

import java.util.List;
import java.util.Optional;

/**
 * Port for persisting and loading Areas.
 */
public interface AreaRepository {

    List<Area> findAll();

    Optional<Area> findById(String id);

    /** Find top-level areas (those with no parent). */
    List<Area> findRootAreas();

    Area save(Area area);

    void delete(String id);
}
