// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.save;

/** One run save slot (spec §4.6); {@link #load()} returns null when the slot is empty. */
public interface SaveStore {
    String load();

    void save(String json);

    void delete();
}
