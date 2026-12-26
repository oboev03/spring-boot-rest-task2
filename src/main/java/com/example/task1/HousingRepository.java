package com.example.task1;

import java.util.*;
import org.springframework.stereotype.Repository;

@Repository
class HousingRepository {
    private final Map<Class<?>, Map<Long, Object>> tables = new HashMap<>();
    private long sequence;

    long nextId() {
        return ++sequence;
    }

    private Map<Long, Object> table(Class<?> type) {
        return tables.computeIfAbsent(type, key -> new LinkedHashMap<>());
    }

    <T> List<T> all(Class<T> type) {
        return table(type).values().stream().map(type::cast).toList();
    }

    <T> T find(Class<T> type, long id) {
        return type.cast(table(type).get(id));
    }

    void save(long id, Object item) {
        table(item.getClass()).put(id, item);
    }

    void delete(Class<?> type, long id) {
        table(type).remove(id);
    }
}
