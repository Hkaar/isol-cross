// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

/**
 * A drawable piece. {@code shapes} runs inside an open ShapeRenderer pass (skinned frames are queued on the
 * chrome); {@code text} runs inside an open batch after the queue was flushed.
 */
public interface Widget {
    void shapes(Ui ui);

    void text(Ui ui);
}
