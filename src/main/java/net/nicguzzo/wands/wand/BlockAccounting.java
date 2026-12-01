package net.nicguzzo.wands.wand;

public class BlockAccounting {
    // Local materials still owed for completed placements.
    public int placed = 0;
    public int needed = 0;
    public long in_player = 0;
    int in_network = 0;

    long available() {
        return in_player + in_network;
    }
}
