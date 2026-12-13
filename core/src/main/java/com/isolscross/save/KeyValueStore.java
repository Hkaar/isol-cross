// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.save;

/** Minimal string storage that save slots sit on; libGDX {@code Preferences} backs it in the game. */
public interface KeyValueStore {
    /** The value, or null when the key is absent. */
    String get(String key);

    void put(String key, String value);

    void remove(String key);
}
