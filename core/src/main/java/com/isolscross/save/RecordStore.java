package com.isolscross.save;

/** Local best-record storage; {@link #load()} returns null when nothing was saved yet. */
public interface RecordStore {
    String load();

    void save(String json);
}
