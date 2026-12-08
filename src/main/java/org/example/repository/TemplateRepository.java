package org.example.repository;

import java.util.List;
import java.util.UUID;

public interface TemplateRepository<ID, T> extends Repository<ID, T> {
    public List<T> getAllToPerson(UUID userId);
}
