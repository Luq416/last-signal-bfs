package de.tum.cit.fop.platformer;

import java.util.ArrayList;
import java.util.List;
import static de.tum.cit.fop.platformer.LevelMap.*;

/** Tracks the ordered circuit separately from keys, inventory and relay saves. */
final class PowerCircuit {
    private static final List<Integer> ORDER = List.of(SWITCH_TWO, SWITCH_ONE, SWITCH_THREE);
    private final List<PowerSwitch> stations = new ArrayList<>();
    private final List<Integer> sequence;
    private int connected;

    /** Only require numbered switches actually present in an imported map. */
    PowerCircuit(LevelMap map) {
        sequence = ORDER.stream().filter(id -> map.count(id) > 0).toList();
    }

    /** Registers the same cabinet that the renderer will draw. */
    void add(PowerSwitch station) {
        stations.add(station);
    }

    /** Reports whether to show the circuit controls. */
    boolean present() {
        return !stations.isEmpty();
    }

    /** True on ordinary maps and after the last stage of a circuit. */
    boolean powered() {
        return connected == sequence.size();
    }

    /** Shows the number of energized stages. */
    String progress() {
        return connected + "/" + sequence.size();
    }

    /** Selects a station by hitbox so walking past never changes the circuit. */
    PowerSwitch at(Player player) {
        for (PowerSwitch station : stations) {
            if (player.body.touches(station.spawn)) return station;
        }
        return null;
    }

    /** Trips all relays on a wrong press. The reset station also works mid-sequence. */
    String activate(Player player) {
        PowerSwitch station = at(player);
        if (station == null) return "Stand at a switch";
        if (station.id == RESET || (!powered() && station.id != sequence.get(connected))) {
            connected = 0;
            for (PowerSwitch item : stations) item.live = false;
            return station.id == RESET ? "Circuit reset" : "Overload!   /   Circuit reset";
        }
        if (powered()) return "Power online";
        connected++;
        for (PowerSwitch item : stations) {
            if (item.id == station.id) item.live = true;
        }
        return powered() ? "Power restored" : "Connected   /   " + progress();
    }

    /** Counts the correctly connected prefix of the puzzle. */
    int connected() {
        return connected;
    }

    /** Rebuilds the switch lights without firing another activation. */
    void restore(int count) {
        var active = sequence.subList(0, count);
        connected = count;
        for (PowerSwitch station : stations) station.live = active.contains(station.id);
    }
}
