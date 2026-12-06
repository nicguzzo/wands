package net.nicguzzo.wands.wand;

import net.minecraft.core.Direction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.items.WandItem;
import net.nicguzzo.wands.utils.WandUtils;
import net.nicguzzo.wands.wand.modes.*;

import java.util.EnumSet;
import java.util.Map;

public class WandProps {
    public enum Mode {
        DIRECTION {
            public String toString() {
                return "wands.modes.direction";
            }

            public WandMode new_mode() {
                return new DirectionMode();
            }

            public boolean can_target_air() {
                return false;
            }

            public int n_clicks() {
                return 1;
            }

            public boolean supports_pin() {
                return false;
            }
        }, ROW_COL {
            public String toString() {
                return "wands.modes.row_col";
            }

            public WandMode new_mode() {
                return new RowColMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 1;
            }

            public boolean offsets_pos_internally() {
                return true;
            }
        }, FILL {
            public String toString() {
                return "wands.modes.fill";
            }

            public WandMode new_mode() {
                return new FillMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 2;
            }
        }, AREA {
            public String toString() {
                return "wands.modes.area";
            }

            public WandMode new_mode() {
                return new AreaMode();
            }

            public boolean can_target_air() {
                return false;
            }

            public int n_clicks() {
                return 1;
            }
        }, GRID {
            public String toString() {
                return "wands.modes.grid";
            }

            public WandMode new_mode() {
                return new GridMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 1;
            }

            public boolean offsets_pos_internally() {
                return true;
            }
        }, LINE {
            public String toString() {
                return "wands.modes.line";
            }

            public WandMode new_mode() {
                return new LineMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 2;
            }
        }, CIRCLE {
            public String toString() {
                return "wands.modes.circle";
            }

            public WandMode new_mode() {
                return new CircleMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 2;
            }
        }, BOX {
            public String toString() {
                return "wands.modes.box";
            }

            public WandMode new_mode() {
                return new BoxMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 1;
            }
        }, VEIN {
            public String toString() {
                return "wands.modes.vein";
            }

            public WandMode new_mode() {
                return new VeinMode();
            }

            public boolean can_target_air() {
                return false;
            }

            public int n_clicks() {
                return 1;
            }
        }, BLAST {
            public String toString() {
                return "wands.modes.blast";
            }

            public WandMode new_mode() {
                return new BlastMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 1;
            }

            public boolean supports_pin() {
                return false;
            }
        }, SPHERE {
            public String toString() {
                return "wands.modes.sphere";
            }

            public WandMode new_mode() {
                return new SphereMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 2;
            }
        }, ROCK {
            public String toString() {
                return "wands.modes.rock";
            }

            public WandMode new_mode() {
                return new RockMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 1;
            }
        }, COPY {
            public String toString() {
                return "wands.modes.copy";
            }

            public WandMode new_mode() {
                return new CopyMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 2;
            }
        }, PASTE {
            public String toString() {
                return "wands.modes.paste";
            }

            public WandMode new_mode() {
                return new PasteMode();
            }

            public boolean can_target_air() {
                return true;
            }

            public int n_clicks() {
                return 1;
            }
        };

        public abstract WandMode new_mode();

        public abstract boolean can_target_air();

        public abstract int n_clicks();

        public boolean supports_pin() {
            return true;
        }

        /** Whether this mode applies its own pos.relative(side,1) offset in place_in_buffer. */
        public boolean offsets_pos_internally() {
            return false;
        }
    }

    public enum Orientation {
        ROW {
            public String toString() {
                return "wands.orientation.row";
            }
        }, COL {
            public String toString() {
                return "wands.orientation.col";
            }
        };
    }

    public enum Plane {
        XZ, XY, YZ
    }

    public enum MirrorAxis {
        NONE, LEFT_RIGHT, FRONT_BACK
    }

    public enum StateMode {
        CLONE {
            public String toString() {
                return "wands.state_mode.clone";
            }
        }, APPLY {
            public String toString() {
                return "wands.state_mode.apply";
            }
        }, APPLY_FLIP {
            public String toString() {
                return "wands.state_mode.apply_flip";
            }
        }, TARGET {
            public String toString() {
                return "wands.state_mode.target";
            }
        }
    }

    public enum Action {
        PLACE {
            public String toString() {
                return "wands.action.place";
            }
        }, REPLACE {
            public String toString() {
                return "wands.action.replace";
            }
        }, DESTROY {
            public String toString() {
                return "wands.action.destroy";
            }
        }, USE {
            public String toString() {
                return "wands.action.use";
            }
        }
    }

    public enum Flag {
        INVERTED("inverted", "invert", false),
        CFILLED("cfill", "filled", false),
        EVEN("circle_even", "even_size", false),
        DIAGSPREAD("diag_spread", "orthogonal_only", false),
        MATCHSTATE("match_state", "match_state", false),
        INCSELBLOCK("inc_sel_block", "include_block", true),
        STAIRSLAB("stair_slab", "slab_flip", false),
        RFILLED("rfill", "filled", true),
        TARGET_AIR("target_air", "target_air", false),
        CLEAR_P1("clear_p1", "keep_start", true),
        BOX_INVERTED("box_inverted", "box_invert", false),
        BACKPACK_MAGIC_BAGS("backpack_magic_bags", "access_magic_bags", true);

        private final String nbtKey;
        public final String labelKey;
        private final boolean defaultValue;

        Flag(String nbtKey, String labelKey, boolean defaultValue) {
            this.nbtKey = nbtKey;
            this.labelKey = labelKey;
            this.defaultValue = defaultValue;
        }

        public String toString() { return nbtKey; }
        public boolean get_default() { return defaultValue; }
    }

    public enum Value {
        MULTIPLIER("multiplier", "multiplier"),
        ROWCOLLIM("row_col_limit", "limit"),
        AREALIM("area_limit", "limit"),
        BLASTRAD("blast_radius", "blast_radius"),
        GRIDM("grid_m", "grid_m"),
        GRIDN("grid_n", "grid_n"),
        GRIDMS("grid_msp", "grid_m_skip"),
        GRIDNS("grid_nsp", "grid_n_skip"),
        GRIDMOFF("grid_moff", "grid_m_offset"),
        GRIDNOFF("grid_noff", "grid_n_offset"),
        MIRRORAXIS("mirror_axis", "mirror"),
        SKIPBLOCK("skip_block", "skip_block"),
        BOX_W("box_w", "box_width"),
        BOX_H("box_h", "box_height"),
        BOX_OX("box_ox", "box_offset_x"),
        BOX_OY("box_oy", "box_offset_y"),
        BOX_DEPTH("box_d", "box_depth"),
        ROCK_RADIUS("rock_radius", "rock_radius"),
        ROCK_NOISE("rock_noise", "rock_noise"),
        REACH_DISTANCE("reach_distance", "reach_distance"),
        REPLACE_MODE("replace_mode", "replace_blocks");

        private final String nbtKey;
        public final String labelKey;
        public int def = 0;
        public int min = 0;
        public int max = 2048;
        public Value coval = null;

        Value(String nbtKey, String labelKey) {
            this.nbtKey = nbtKey;
            this.labelKey = labelKey;
        }

        public String toString() { return nbtKey; }

        static {
            MULTIPLIER.def = 1;
            MULTIPLIER.min = 1;
            MULTIPLIER.max = 16;
            ROWCOLLIM.def = 0;
            ROWCOLLIM.min = 0;
            BLASTRAD.def = 4;
            BLASTRAD.min = 4;
            BLASTRAD.max = 16;
            GRIDM.coval = GRIDN;
            GRIDN.coval = GRIDM;
            GRIDM.min = 1;
            GRIDN.min = 1;
            MIRRORAXIS.min = 0;
            MIRRORAXIS.max = 2;
            SKIPBLOCK.max = 100;
            BOX_W.min = 1;
            BOX_W.def = 3;
            BOX_H.min = 1;
            BOX_H.def = 3;
            BOX_DEPTH.def = 3;
            BOX_DEPTH.min = 1;
            ROCK_RADIUS.min=0;
            ROCK_RADIUS.def=2;
            ROCK_NOISE.min=0;
            ROCK_NOISE.max=16;
            ROCK_NOISE.def=3;
            REACH_DISTANCE.def=0;
            REACH_DISTANCE.min=0;
            REACH_DISTANCE.max=100;
            REPLACE_MODE.def=1;
            REPLACE_MODE.min=0;
            REPLACE_MODE.max=2;
        }
    }

    static public Mode[] modes = Mode.values();
    static public Action[] actions = Action.values();
    static public Orientation[] orientations = Orientation.values();
    static public Plane[] planes = Plane.values();
    static public Direction.Axis[] axes = Direction.Axis.values();
    static public Rotation[] rotations = Rotation.values();
    static public StateMode[] state_modes = StateMode.values();
    static public MirrorAxis[] mirrorAxes = MirrorAxis.values();

    // Mode-specific flag mappings: which flags apply to which modes
    public static final Map<Flag, EnumSet<Mode>> FLAG_MODES = Map.ofEntries(
        Map.entry(Flag.INVERTED, EnumSet.of(Mode.DIRECTION)),
        Map.entry(Flag.BOX_INVERTED, EnumSet.of(Mode.BOX)),
        Map.entry(Flag.CFILLED, EnumSet.of(Mode.CIRCLE)),
        Map.entry(Flag.EVEN, EnumSet.of(Mode.CIRCLE)),
        Map.entry(Flag.DIAGSPREAD, EnumSet.of(Mode.AREA)),
        Map.entry(Flag.MATCHSTATE, EnumSet.of(Mode.AREA, Mode.VEIN,Mode.ROW_COL)),
        Map.entry(Flag.INCSELBLOCK, EnumSet.of(Mode.FILL, Mode.LINE, Mode.CIRCLE, Mode.COPY, Mode.SPHERE, Mode.PASTE, Mode.BOX)),  // Two-click modes + paste/box
        Map.entry(Flag.STAIRSLAB, EnumSet.allOf(Mode.class)),  // All modes
        Map.entry(Flag.RFILLED, EnumSet.of(Mode.FILL)),
        Map.entry(Flag.TARGET_AIR, EnumSet.of(Mode.ROW_COL, Mode.GRID, Mode.COPY, Mode.PASTE, Mode.BOX, Mode.ROCK, Mode.LINE, Mode.CIRCLE, Mode.FILL, Mode.SPHERE)),
        Map.entry(Flag.BACKPACK_MAGIC_BAGS, EnumSet.noneOf(Mode.class)),  // Tools menu setting, not mode-specific
        Map.entry(Flag.CLEAR_P1, EnumSet.of(Mode.ROW_COL, Mode.FILL, Mode.AREA, Mode.GRID, Mode.LINE, Mode.CIRCLE, Mode.BOX, Mode.VEIN, Mode.SPHERE, Mode.ROCK, Mode.COPY, Mode.PASTE))  // All pin-capable modes
    );

    // Mode-specific value mappings: which values apply to which modes
    public static final Map<Value, EnumSet<Mode>> VALUE_MODES = Map.ofEntries(
        Map.entry(Value.MULTIPLIER, EnumSet.of(Mode.DIRECTION)),
        Map.entry(Value.ROWCOLLIM, EnumSet.of(Mode.ROW_COL)),
        Map.entry(Value.AREALIM, EnumSet.of(Mode.AREA, Mode.VEIN)),
        Map.entry(Value.BLASTRAD, EnumSet.of(Mode.BLAST)),
        Map.entry(Value.GRIDM, EnumSet.of(Mode.GRID)),
        Map.entry(Value.GRIDN, EnumSet.of(Mode.GRID)),
        Map.entry(Value.GRIDMS, EnumSet.of(Mode.GRID)),
        Map.entry(Value.GRIDNS, EnumSet.of(Mode.GRID)),
        Map.entry(Value.GRIDMOFF, EnumSet.of(Mode.GRID)),
        Map.entry(Value.GRIDNOFF, EnumSet.of(Mode.GRID)),
        Map.entry(Value.MIRRORAXIS, EnumSet.of(Mode.PASTE)),
        Map.entry(Value.SKIPBLOCK, EnumSet.of(Mode.AREA)),
        Map.entry(Value.BOX_W, EnumSet.of(Mode.BOX)),
        Map.entry(Value.BOX_H, EnumSet.of(Mode.BOX)),
        Map.entry(Value.BOX_OX, EnumSet.of(Mode.BOX)),
        Map.entry(Value.BOX_OY, EnumSet.of(Mode.BOX)),
        Map.entry(Value.BOX_DEPTH, EnumSet.of(Mode.BOX)),
        Map.entry(Value.ROCK_RADIUS, EnumSet.of(Mode.ROCK)),
        Map.entry(Value.ROCK_NOISE, EnumSet.of(Mode.ROCK)),
        Map.entry(Value.REACH_DISTANCE, EnumSet.allOf(Mode.class)),
        Map.entry(Value.REPLACE_MODE, EnumSet.of(Mode.DIRECTION, Mode.ROW_COL, Mode.FILL, Mode.AREA, Mode.GRID, Mode.LINE,
            Mode.CIRCLE, Mode.PASTE, Mode.BOX, Mode.SPHERE, Mode.ROCK))
    );

    // Modes where state_mode (block state) applies
    // PASTE returns early in state_for_placement(), COPY/BLAST don't place blocks
    public static final EnumSet<Mode> STATE_MODE_MODES = EnumSet.of(
        Mode.DIRECTION, Mode.ROW_COL, Mode.LINE, Mode.CIRCLE, Mode.SPHERE,
        Mode.FILL, Mode.AREA, Mode.BOX, Mode.GRID, Mode.VEIN
    );

    // Modes where rotation setting is relevant (for HUD display)
    public static final EnumSet<Mode> ROTATION_MODES = EnumSet.of(Mode.GRID, Mode.PASTE);

    // Action-to-mode mappings: which actions apply to which modes
    // COPY ignores actions entirely, BLAST only supports DESTROY, VEIN doesn't support PLACE
    public static final Map<Action, EnumSet<Mode>> ACTION_MODES = Map.of(
        Action.PLACE, EnumSet.of(Mode.DIRECTION, Mode.ROW_COL, Mode.FILL, Mode.AREA, Mode.GRID, Mode.LINE,
            Mode.CIRCLE, Mode.PASTE, Mode.BOX, Mode.SPHERE, Mode.ROCK),
        Action.REPLACE, EnumSet.of(Mode.DIRECTION, Mode.ROW_COL, Mode.FILL, Mode.AREA, Mode.GRID, Mode.LINE,
            Mode.CIRCLE, Mode.PASTE, Mode.BOX, Mode.VEIN, Mode.SPHERE, Mode.ROCK),
        Action.DESTROY, EnumSet.of(Mode.DIRECTION, Mode.ROW_COL, Mode.FILL, Mode.AREA, Mode.GRID, Mode.LINE,
            Mode.CIRCLE, Mode.PASTE, Mode.BOX, Mode.VEIN, Mode.BLAST, Mode.SPHERE, Mode.ROCK),
        Action.USE, EnumSet.of(Mode.DIRECTION, Mode.ROW_COL, Mode.FILL, Mode.AREA, Mode.GRID, Mode.LINE,
            Mode.CIRCLE, Mode.BOX, Mode.VEIN, Mode.SPHERE, Mode.ROCK)
    );

    // Helper to check if an action applies to a mode
    public static boolean actionAppliesTo(Action action, Mode mode) {
        EnumSet<Mode> modes = ACTION_MODES.get(action);
        return modes != null && modes.contains(mode);
    }

    // Check if any action applies to a mode (for hiding entire action row)
    public static boolean anyActionAppliesTo(Mode mode) {
        for (Action action : Action.values()) {
            if (actionAppliesTo(action, mode)) {
                return true;
            }
        }
        return false;
    }

    // Check if a mode has multiple valid actions (worth showing/toggling)
    public static boolean hasMultipleActions(Mode mode) {
        int count = 0;
        for (Action action : actions) {
            if (actionAppliesTo(action, mode)) {
                count++;
                if (count > 1) return true;
            }
        }
        return false;
    }

    /*
     * Axis (Direction.Axis X/Y/Z) usage:
     *
     * 1. ALL MODES - Pillar block orientation:
     *    When state_mode is APPLY or TARGET, the axis setting determines the
     *    orientation of RotatedPillarBlock types (logs, pillars, etc.)
     *    See: Wand.java get_target_state() - sets RotatedPillarBlock.AXIS
     *
     * 2. FILL MODE ONLY - Hollow fill direction:
     *    When RFILLED flag is OFF (hollow mode), axis determines which direction
     *    the hollow tube runs:
     *    - X axis: Horizontal tube along X (Y and Z walls filled, X ends open)
     *    - Y axis: Vertical tube (X and Z walls filled, top/bottom open)
     *    - Z axis: Horizontal tube along Z (X and Y walls filled, Z ends open)
     *    See: Wand.java fill() method hollow logic
     */

    // Helper to check if state_mode applies to a mode
    public static boolean stateModeAppliesTo(Mode mode) {
        return STATE_MODE_MODES.contains(mode);
    }

    // Helper to check if rotation is relevant for a mode (for HUD display)
    public static boolean rotationAppliesTo(Mode mode) {
        return ROTATION_MODES.contains(mode);
    }

    // Helper methods to check if a flag/value applies to a mode
    public static boolean flagAppliesTo(Flag flag, Mode mode) {
        EnumSet<Mode> modes = FLAG_MODES.get(flag);
        return modes != null && modes.contains(mode);
    }

    public static boolean valueAppliesTo(Value value, Mode mode) {
        EnumSet<Mode> modes = VALUE_MODES.get(value);
        return modes != null && modes.contains(mode);
    }

    public static EnumSet<Mode> getModesForFlag(Flag flag) {
        return FLAG_MODES.getOrDefault(flag, EnumSet.noneOf(Mode.class));
    }

    public static EnumSet<Mode> getModesForValue(Value value) {
        return VALUE_MODES.getOrDefault(value, EnumSet.noneOf(Mode.class));
    }

    // Validates that all Flag, Value, and Action enums have mode mappings
    // Logs warnings for missing mappings to help catch drift during development
    public static void validateMappings() {
        for (Flag flag : Flag.values()) {
            if (!FLAG_MODES.containsKey(flag)) {
                WandsMod.LOGGER.warn("[WandProps] Flag {} has no mode mapping in FLAG_MODES", flag.name());
            }
        }
        for (Value value : Value.values()) {
            if (!VALUE_MODES.containsKey(value)) {
                WandsMod.LOGGER.warn("[WandProps] Value {} has no mode mapping in VALUE_MODES", value.name());
            }
        }
        for (Action action : Action.values()) {
            if (!ACTION_MODES.containsKey(action)) {
                WandsMod.LOGGER.warn("[WandProps] Action {} has no mode mapping in ACTION_MODES", action.name());
            }
        }
    }

    // Run validation when class loads
    static {
        validateMappings();
    }

    static public boolean getFlag(ItemStack stack, Flag flag) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            if (tag.contains(flag.toString())) {
                return Compat.getBoolean(tag,flag.toString()).orElse(flag.get_default());
            } else {
                tag.putBoolean(flag.toString(), flag.get_default());
                return flag.get_default();
            }
        }
        return false;
    }

    static public void setFlag(ItemStack stack, Flag flag, boolean f) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            tag.putBoolean(flag.toString(), f);
            Compat.saveCustomData(stack, tag);
        }
    }

    static public void toggleFlag(ItemStack stack, Flag flag) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            boolean b = getFlag(stack, flag);
            tag.putBoolean(flag.toString(), !b);
            Compat.saveCustomData(stack, tag);
        }
    }

    static public void setVal(ItemStack stack, Value v, int n) {
        if (WandUtils.is_wand(stack)) {
            if (n > v.max) n = v.max;
            if (n < v.min) n = v.min;
            //stack.getOrCreateTag().putInt(v.toString(), n);
            CompoundTag tag = Compat.getTags(stack);
            tag.putInt(v.toString(), n);
            Compat.saveCustomData(stack, tag);
        }
    }

    static public void incVal(ItemStack stack, Value v, int inc, int max) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            int n = Compat.getInt(tag,v.toString()).orElse(v.def);
            if (n > v.max) n = v.max;
            if (n < v.min) n = v.min;
            int newVal = Math.min(n + inc, max);
            if (newVal != n) {
                tag.putInt(v.toString(), newVal);
                Compat.saveCustomData(stack, tag);
            }
        }
    }

    static public void incVal(ItemStack stack, Value v, int inc) {
        incVal(stack, v, inc, v.max);
    }

    static public void decVal(ItemStack stack, Value v, int dec, int min) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            int n = Compat.getInt(tag,v.toString()).orElse(v.def);
            if (n > v.max) n = v.max;
            if (n < v.min) n = v.min;
            int newVal = Math.max(n - dec, min);
            if (newVal != n) {
                tag.putInt(v.toString(), newVal);
                Compat.saveCustomData(stack, tag);
            }
        }
    }

    static public void decVal(ItemStack stack, Value v, int dec) {
        decVal(stack, v, dec, v.min);
    }

    static public int getVal(ItemStack stack, Value v) {
        if (!WandUtils.is_wand(stack)) {
            return -1;
        }
        CompoundTag tag = Compat.getTags(stack);
        int i;
        if(!tag.contains(v.toString())){
            i=v.def;
        }else {
            i = Compat.getInt(tag,v.toString()).orElse(v.def);
        }
        if (i > v.max) {
            i = v.max;
            tag.putInt(v.toString(), i);
            Compat.saveCustomData(stack, tag);
        }
        if (i < v.min) {
            i = v.min;
            tag.putInt(v.toString(), i);
            Compat.saveCustomData(stack, tag);
        }
        if (i < v.min) {
            return v.min;
        } else if (i > v.max) {
            return v.max;
        }
        return i;
    }

    static public Mode getMode(ItemStack stack) {
        if (!WandUtils.is_wand(stack)) {
            return Mode.DIRECTION;
        }
        CompoundTag tag = Compat.getTags(stack);
        int m = Compat.getInt(tag,"mode").orElse(0);
        if (m >= 0 && m < modes.length) {
            return modes[m];
        }
        return Mode.DIRECTION;
    }

    static public void setMode(ItemStack stack, Mode mode) {
        if (!WandUtils.is_wand(stack)) {
            return;
        }
        CompoundTag tag = Compat.getTags(stack);
        //WandsMod.LOGGER.info("tag: "+tag);
        tag.putInt("mode", mode.ordinal());
        Compat.saveCustomData(stack, tag);
    }

    static public void nextMode(ItemStack stack, boolean can_blast) {
        if (!WandUtils.is_wand(stack)) {
            return;
        }
        CompoundTag tag = Compat.getTags(stack);
        int mode = (Compat.getInt(tag,"mode").orElse(0) + 1) % (modes.length);

        if (mode == Mode.VEIN.ordinal() && !WandsMod.config.enable_vein_mode) {
            mode = Mode.BLAST.ordinal();
        }
        if ((!can_blast && mode == Mode.BLAST.ordinal()) || (!WandsMod.config.enable_blast_mode && mode == Mode.BLAST.ordinal())) {
            mode = Mode.DIRECTION.ordinal();
        }
        switchMode(stack, modes[mode]);
    }

    static public void prevMode(ItemStack stack, boolean can_blast) {
        if (!WandUtils.is_wand(stack)) {
            return;
        }
        CompoundTag tag = Compat.getTags(stack);
        int mode = Compat.getInt(tag,"mode").orElse(1) - 1;
        if (mode < 0) {
            mode = modes.length - 1;
        }
        if ((!can_blast && mode == Mode.BLAST.ordinal()) || (!WandsMod.config.enable_blast_mode && mode == Mode.BLAST.ordinal())) {
            mode = Mode.BLAST.ordinal() - 1;
        }
        if (mode == Mode.VEIN.ordinal() && !WandsMod.config.enable_vein_mode) {
            mode = Mode.VEIN.ordinal() - 1;
        }
        switchMode(stack, modes[mode]);
    }

    static public Orientation getOrientation(ItemStack stack) {
        if (!WandUtils.is_wand(stack)) {
            return Orientation.ROW;
        }
        CompoundTag tag = Compat.getTags(stack);
        return orientations[Compat.getInt(tag,"orientation").orElse(0)];
    }

    static public void setOrientation(ItemStack stack, Orientation o) {
        if (!WandUtils.is_wand(stack)) {
            return;
        }
        CompoundTag tag = Compat.getTags(stack);
        tag.putInt("orientation", o.ordinal());
        Compat.saveCustomData(stack, tag);

    }

    static public void nextOrientation(ItemStack stack) {
        if (!WandUtils.is_wand(stack)) {
            return;
        }
        CompoundTag tag = Compat.getTags(stack);
        int o = (Compat.getInt(tag,"orientation").orElse(0) + 1) % 2;
        tag.putInt("orientation", o);

        Compat.saveCustomData(stack, tag);

    }

    static public Plane getPlane(ItemStack stack) {
        Plane plane = Plane.XZ;
        if (!WandUtils.is_wand(stack)) {
            return plane;
        }
        CompoundTag tag = Compat.getTags(stack);
        int p = Compat.getInt(tag,"plane").orElse(0);
        Compat.saveCustomData(stack, tag);
        if (p >= 0 && p < planes.length) plane = planes[p];
        return plane;
    }

    static public void setPlane(ItemStack stack, Plane p) {
        if (!WandUtils.is_wand(stack)) {
            return;
        }
        CompoundTag tag = Compat.getTags(stack);
        tag.putInt("plane", p.ordinal());
        Compat.saveCustomData(stack, tag);

    }

    static public void nextPlane(ItemStack stack) {
        if (!WandUtils.is_wand(stack)) {
            return;
        }
        CompoundTag tag = Compat.getTags(stack);
        int plane = (Compat.getInt(tag,"plane").orElse(0) + 1) % 3;
        tag.putInt("plane", plane);

        Compat.saveCustomData(stack, tag);

    }

    static public Rotation getRotation(ItemStack stack) {
        if (!WandUtils.is_wand(stack)) {
            return Rotation.NONE;
        }
        CompoundTag tag = Compat.getTags(stack);
        return rotations[Compat.getInt(tag,"rotation").orElse(0)];
    }

    static public void nextRotation(ItemStack stack) {
        if (!WandUtils.is_wand(stack)) {
            return;
        }
        CompoundTag tag = Compat.getTags(stack);
        int rot = (Compat.getInt(tag,"rotation").orElse(0) + 1) % rotations.length;
        tag.putInt("rotation", rot);
        Compat.saveCustomData(stack, tag);
    }

    static public void setRotation(ItemStack stack, Rotation rot) {
        if (!WandUtils.is_wand(stack)) {
            return;
        }
        CompoundTag tag = Compat.getTags(stack);
        tag.putInt("rotation", rot.ordinal());
        Compat.saveCustomData(stack, tag);
    }

    static public Rotation getBlockRotation(ItemStack stack) {
        if (!WandUtils.is_wand(stack)) {
            return Rotation.NONE;
        }
        CompoundTag tag = Compat.getTags(stack);
        int r = Compat.getInt(tag, "block_rotation").orElse(0);
        if (r >= 0 && r < rotations.length) return rotations[r];
        return Rotation.NONE;
    }

    static public void setBlockRotation(ItemStack stack, Rotation rot) {
        if (!WandUtils.is_wand(stack)) {
            return;
        }
        CompoundTag tag = Compat.getTags(stack);
        tag.putInt("block_rotation", rot.ordinal());
        Compat.saveCustomData(stack, tag);
    }

    static public Action getAction(ItemStack stack) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            int m = Compat.getInt(tag,"action").orElse(0);
            if (m < actions.length) return actions[m];
        }
        return Action.PLACE;
    }

    /** Sets the current action and saves it as the user's preferred action. */
    static public void setAction(ItemStack stack, Action a) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            if (WandsMod.config.disable_destroy_replace && (a == Action.DESTROY || a == Action.REPLACE)) {
                a = Action.PLACE;
            }
            tag.putInt("action", a.ordinal());
            tag.putInt("preferred_action", a.ordinal());
            Compat.saveCustomData(stack, tag);
        }
    }

    static public Action getPreferredAction(ItemStack stack) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            if (tag.contains("preferred_action")) {
                int m = Compat.getInt(tag, "preferred_action").orElse(0);
                if (m >= 0 && m < actions.length) return actions[m];
            }
        }
        return Action.PLACE;
    }

    /** Sets the current action without updating the preferred action. For internal/system use only (e.g. switchMode forcing DESTROY). */
    static public void forceAction(ItemStack stack, Action a) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            if (WandsMod.config.disable_destroy_replace && (a == Action.DESTROY || a == Action.REPLACE)) {
                a = Action.PLACE;
            }
            tag.putInt("action", a.ordinal());
            Compat.saveCustomData(stack, tag);
        }
    }

    static public void nextAction(ItemStack stack) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            int a = (Compat.getInt(tag,"action").orElse(0) + 1) % (actions.length);
            if (WandsMod.config.disable_destroy_replace && (a == Action.DESTROY.ordinal() || a == Action.REPLACE.ordinal())) {
                a = Action.USE.ordinal();
            }
            tag.putInt("action", a);
            tag.putInt("preferred_action", a);
            Compat.saveCustomData(stack, tag);
        }
    }

    static public void prevAction(ItemStack stack) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            int a = Compat.getInt(tag,"action").orElse(0) - 1;
            if (a < 0) {
                a = actions.length - 1;
            }
            if (WandsMod.config.disable_destroy_replace && (a == Action.DESTROY.ordinal() || a == Action.REPLACE.ordinal())) {
                a = Action.PLACE.ordinal();
            }
            tag.putInt("action", a);
            tag.putInt("preferred_action", a);
            Compat.saveCustomData(stack, tag);
        }
    }

    // Mode-aware action cycling: only cycles to actions valid for the given mode
    static public void nextAction(ItemStack stack, Mode mode) {
        if (WandUtils.is_wand(stack)) {
            if (!anyActionAppliesTo(mode)) return;
            CompoundTag tag = Compat.getTags(stack);
            int current = Compat.getInt(tag, "action").orElse(0);
            int a = current;
            for (int i = 0; i < actions.length; i++) {
                a = (a + 1) % actions.length;
                if (isActionValidForMode(actions[a], mode)) {
                    tag.putInt("action", a);
                    tag.putInt("preferred_action", a);
                    Compat.saveCustomData(stack, tag);
                    return;
                }
            }
        }
    }

    static public void prevAction(ItemStack stack, Mode mode) {
        if (WandUtils.is_wand(stack)) {
            if (!anyActionAppliesTo(mode)) return;
            CompoundTag tag = Compat.getTags(stack);
            int current = Compat.getInt(tag, "action").orElse(0);
            int a = current;
            for (int i = 0; i < actions.length; i++) {
                a = a - 1;
                if (a < 0) a = actions.length - 1;
                if (isActionValidForMode(actions[a], mode)) {
                    tag.putInt("action", a);
                    tag.putInt("preferred_action", a);
                    Compat.saveCustomData(stack, tag);
                    return;
                }
            }
        }
    }

    // After a mode switch, ensure the current action is valid for the new mode.
    // Used by both keybind mode cycling (server-side) and WandScreen (client-side).
    static public void validateAction(ItemStack stack, Mode mode) {
        if (!WandUtils.is_wand(stack)) return;
        if (!anyActionAppliesTo(mode)) return; // Mode ignores actions (e.g. COPY)
        Action current = getAction(stack);
        if (isActionValidForMode(current, mode)) return; // Already valid
        // Find first valid action
        for (Action a : actions) {
            if (isActionValidForMode(a, mode)) {
                forceAction(stack, a);
                return;
            }
        }
    }

    /**
     * Switch mode and set default action for the new mode.
     * Blast and Vein default to Destroy; all others default to Place.
     * Single source of truth used by both keybinds and WandScreen.
     */
    static public void switchMode(ItemStack stack, Mode newMode) {
        if (!WandUtils.is_wand(stack)) return;
        setMode(stack, newMode);
        if (newMode == Mode.BLAST || newMode == Mode.VEIN) {
            forceAction(stack, Action.DESTROY);
            return;
        }
        Action preferred = getPreferredAction(stack);
        if (isActionValidForMode(preferred, newMode)) {
            forceAction(stack, preferred);
            return;
        }
        Action current = getAction(stack);
        if (!isActionValidForMode(current, newMode)) {
            forceAction(stack, Action.PLACE);
        }
    }

    // Check if an action is valid for a mode, considering config
    static public boolean isActionValidForMode(Action action, Mode mode) {
        if (!actionAppliesTo(action, mode)) return false;
        if (WandsMod.config.disable_destroy_replace &&
            (action == Action.DESTROY || action == Action.REPLACE)) return false;
        return true;
    }

    static public Direction.Axis getAxis(ItemStack stack) {
        Direction.Axis axis = Direction.Axis.Y;
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            int p = Compat.getInt(tag,"axis").orElse(0);
            if (p >= 0 && p < axes.length) axis = axes[p];
        }
        return axis;
    }

    static public void setAxis(ItemStack stack, Direction.Axis axis) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            tag.putInt("axis", axis.ordinal());
            Compat.saveCustomData(stack, tag);
        }
    }

    static public void setAxis(ItemStack stack, int a) {
        if (stack != null && WandUtils.is_wand(stack) && !stack.isEmpty()) {
            CompoundTag tag = Compat.getTags(stack);
            tag.putInt("axis", a);
            Compat.saveCustomData(stack, tag);
        }
    }

    static public void nextAxis(ItemStack stack) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            int axis = (Compat.getInt(tag,"axis").orElse(0) + 1) % 3;
            tag.putInt("axis", axis);
            Compat.saveCustomData(stack, tag);
        }
    }

    static public StateMode getStateMode(ItemStack stack) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            int m = Compat.getInt(tag,"state_mode").orElse(0);
            if (m < state_modes.length) return state_modes[m];
        }
        return StateMode.TARGET;
    }

    static public void setStateMode(ItemStack stack, StateMode mode) {
        if (WandUtils.is_wand(stack)) {
            CompoundTag tag = Compat.getTags(stack);
            tag.putInt("state_mode", mode.ordinal());
            Compat.saveCustomData(stack, tag);
        }
    }

    static public void setGridVal(ItemStack stack, Value v, int n, int limit) {
        if (WandUtils.is_wand(stack)) {
            if (n > v.max) n = v.max;
            if (n < v.min) n = v.min;
            CompoundTag tag = Compat.getTags(stack);
            if (v.coval != null) {
                int c = Compat.getInt(tag,v.coval.toString()).orElse(v.coval.def);
                if (c * n > limit) return;  // Would exceed limit
            }
            tag.putInt(v.toString(), n);
            Compat.saveCustomData(stack, tag);
        }
    }

    static public void incGrid(ItemStack stack, Value v, int inc, int limit) {
        int current = getVal(stack, v);
        setGridVal(stack, v, current + inc, limit);
    }

    static public void decGrid(ItemStack stack, Value v, int dec, int limit) {
        int current = getVal(stack, v);
        setGridVal(stack, v, current - dec, limit);
    }

    /**
     * Copies only valid, allowlisted wand property keys from src onto dst,
     * preserving all unrelated NBT/components on dst (durability, enchantments, custom data, etc.).
     */
    static public void copyProps(ItemStack src, ItemStack dst) {
        if (!WandUtils.is_wand(src) || !WandUtils.is_wand(dst)) {
            return;
        }
        CompoundTag srcTag = Compat.getExistingTags(src);
        if (srcTag == null) {
            return;
        }
        WandItem dstWand = (WandItem) dst.getItem();
        CompoundTag dstTag = Compat.getTags(dst);
        boolean changed = false;

        for (Flag flag : Flag.values()) {
            String key = flag.toString();
            if (srcTag.contains(key)) {
                dstTag.putBoolean(key, Compat.getBoolean(srcTag, key).orElse(flag.get_default()));
                changed = true;
            }
        }

        int curGridM = dstTag.contains(Value.GRIDM.toString())
                ? Compat.getInt(dstTag, Value.GRIDM.toString()).orElse(Value.GRIDM.min)
                : Value.GRIDM.min;
        int curGridN = dstTag.contains(Value.GRIDN.toString())
                ? Compat.getInt(dstTag, Value.GRIDN.toString()).orElse(Value.GRIDN.min)
                : Value.GRIDN.min;
        boolean hasGridM = srcTag.contains(Value.GRIDM.toString());
        boolean hasGridN = srcTag.contains(Value.GRIDN.toString());
        for (Value v : Value.values()) {
            if (v == Value.GRIDM || v == Value.GRIDN) {
                continue;
            }
            String key = v.toString();
            if (srcTag.contains(key)) {
                int n = Compat.getInt(srcTag, key).orElse(v.def);
                if (n > v.max) n = v.max;
                if (n < v.min) n = v.min;
                dstTag.putInt(key, n);
                changed = true;
            }
        }
        if (hasGridM || hasGridN) {
            int newM = hasGridM ? Compat.getInt(srcTag, Value.GRIDM.toString()).orElse(Value.GRIDM.min) : curGridM;
            int newN = hasGridN ? Compat.getInt(srcTag, Value.GRIDN.toString()).orElse(Value.GRIDN.min) : curGridN;
            newM = Math.max(Value.GRIDM.min, Math.min(Value.GRIDM.max, newM));
            newN = Math.max(Value.GRIDN.min, Math.min(Value.GRIDN.max, newN));
            if (newM * newN <= dstWand.limit) {
                if (hasGridM) {
                    dstTag.putInt(Value.GRIDM.toString(), newM);
                    changed = true;
                }
                if (hasGridN) {
                    dstTag.putInt(Value.GRIDN.toString(), newN);
                    changed = true;
                }
            }
        }

        if (srcTag.contains("mode")) {
            int m = Compat.getInt(srcTag, "mode").orElse(0);
            if (m >= 0 && m < modes.length) {
                Mode mode = modes[m];
                boolean allowed = true;
                if (mode == Mode.BLAST && (!dstWand.can_blast || (WandsMod.config != null && !WandsMod.config.enable_blast_mode))) {
                    allowed = false;
                }
                if (mode == Mode.VEIN && WandsMod.config != null && !WandsMod.config.enable_vein_mode) {
                    allowed = false;
                }
                if (allowed) {
                    dstTag.putInt("mode", m);
                    changed = true;
                }
            }
        }
        if (srcTag.contains("orientation")) {
            int o = Compat.getInt(srcTag, "orientation").orElse(0);
            if (o >= 0 && o < orientations.length) {
                dstTag.putInt("orientation", o);
                changed = true;
            }
        }
        if (srcTag.contains("plane")) {
            int p = Compat.getInt(srcTag, "plane").orElse(0);
            if (p >= 0 && p < planes.length) {
                dstTag.putInt("plane", p);
                changed = true;
            }
        }
        if (srcTag.contains("rotation")) {
            int r = Compat.getInt(srcTag, "rotation").orElse(0);
            if (r >= 0 && r < rotations.length) {
                dstTag.putInt("rotation", r);
                changed = true;
            }
        }
        if (srcTag.contains("block_rotation")) {
            int r = Compat.getInt(srcTag, "block_rotation").orElse(0);
            if (r >= 0 && r < rotations.length) {
                dstTag.putInt("block_rotation", r);
                changed = true;
            }
        }
        boolean disableDestroyReplace = WandsMod.config != null && WandsMod.config.disable_destroy_replace;
        if (srcTag.contains("action")) {
            int a = Compat.getInt(srcTag, "action").orElse(0);
            if (a >= 0 && a < actions.length) {
                if (disableDestroyReplace && (actions[a] == Action.DESTROY || actions[a] == Action.REPLACE)) {
                    a = Action.PLACE.ordinal();
                }
                dstTag.putInt("action", a);
                changed = true;
            }
        }
        if (srcTag.contains("preferred_action")) {
            int a = Compat.getInt(srcTag, "preferred_action").orElse(0);
            if (a >= 0 && a < actions.length) {
                if (disableDestroyReplace && (actions[a] == Action.DESTROY || actions[a] == Action.REPLACE)) {
                    a = Action.PLACE.ordinal();
                }
                dstTag.putInt("preferred_action", a);
                changed = true;
            }
        }
        if (srcTag.contains("axis")) {
            int a = Compat.getInt(srcTag, "axis").orElse(0);
            if (a >= 0 && a < axes.length) {
                dstTag.putInt("axis", a);
                changed = true;
            }
        }
        if (srcTag.contains("state_mode")) {
            int sm = Compat.getInt(srcTag, "state_mode").orElse(0);
            if (sm >= 0 && sm < state_modes.length) {
                dstTag.putInt("state_mode", sm);
                changed = true;
            }
        }

        if (changed) {
            Compat.saveCustomData(dst, dstTag);
        }
    }
}
