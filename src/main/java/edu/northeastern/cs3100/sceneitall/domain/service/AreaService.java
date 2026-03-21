package edu.northeastern.cs3100.sceneitall.domain.service;

import edu.northeastern.cs3100.sceneitall.domain.model.Area;
import edu.northeastern.cs3100.sceneitall.domain.port.AreaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Service for area CRUD and hierarchy management.
 */
public class AreaService {

    private final AreaRepository areaRepository;

    public AreaService(AreaRepository areaRepository) {
        this.areaRepository = areaRepository;
    }

    public List<Area> getRootAreas() {
        return areaRepository.findRootAreas();
    }

    public List<Area> getAllAreas() {
        return areaRepository.findAll();
    }

    public Optional<Area> getArea(String id) {
        return areaRepository.findById(id);
    }

    public Area createArea(String name, String parentId) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    public void deleteArea(String id) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    public List<Area> getChildAreas(String parentId) {
        return areaRepository.findById(parentId)
                .map(area -> area.getChildAreaIds().stream()
                        .map(areaRepository::findById)
                        .filter(java.util.Optional::isPresent)
                        .map(java.util.Optional::get)
                        .toList())
                .orElse(List.of());
    }

    /** Get all areas as a flat list (for dropdowns, tree views, etc.) */
    public List<Area> getAreaHierarchy() {
        return areaRepository.findAll();
    }
}
