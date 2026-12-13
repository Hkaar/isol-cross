// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.error;

/** A save slot's JSON is damaged or from an unsupported version. */
public class SaveCorruptedException extends Exception {
    private final int slot;

    public SaveCorruptedException(int slot, String message, Throwable cause) {
        super(message, cause);
        this.slot = slot;
    }

    public int getSlot() {
        return slot;
    }
}
