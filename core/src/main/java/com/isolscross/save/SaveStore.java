package com.isolscross.save;

/** The single run save slot (spec §4.6); {@link #load()} returns null when the slot is empty. */
public interface SaveStore {
    String load();

    void save(String json);

    void delete();
}
