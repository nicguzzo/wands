package net.nicguzzo.wands.wand;

import net.nicguzzo.wands.compat.MaterialSource;

import java.util.ArrayList;
import java.util.List;

public class BlockAccounting {
    // Local materials still owed for completed placements.
    public int placed = 0;
    public int needed = 0;
    public long in_player = 0;
    int in_external = 0;
    final List<SourceBalance> sources = new ArrayList<>();

    long available() {
        return in_player + in_external;
    }

    static final class SourceBalance {
        final MaterialSource source;
        int remaining;

        SourceBalance(MaterialSource source, int remaining) {
            this.source = source;
            this.remaining = remaining;
        }
    }
}
