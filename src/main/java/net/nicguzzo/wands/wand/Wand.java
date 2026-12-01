package net.nicguzzo.wands.wand;

//?if  >= 1.21.1 {
import net.minecraft.world.entity.EquipmentSlot;
//?}
//?if  >= 1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.Tool;
import net.minecraft.advancements.AdvancementHolder;
//?}
//?if  >= 1.21.11 {
import net.minecraft.world.level.gamerules.GameRules;
//?}else{
/*import net.minecraft.advancements.Advancement;
import net.minecraft.world.level.GameRules;
*///?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;


import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.compat.PoweredMining;
import net.nicguzzo.wands.compat.RcId;
import net.nicguzzo.wands.compat.claims.ClaimDispatch;
import net.nicguzzo.wands.config.WandsConfig;
import net.nicguzzo.wands.items.MagicBagItem;
import net.nicguzzo.wands.items.PaletteItem;
import net.nicguzzo.wands.items.WandItem;
import net.nicguzzo.wands.mixin.DropExperienceBlockAccessor;
import net.nicguzzo.wands.networking.Networking;
import net.nicguzzo.wands.utils.BlockBuffer;

import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.utils.WandUtils;
import net.nicguzzo.wands.wand.WandProps.Mode;

import java.util.*;
import java.util.function.Consumer;

//TODO more geometric shapes and curves
//TODO lava and powder snow bucket retreive when enough empty buckets and space in inv
//TODO fix mirroring and rotation
//TODO augmentation items, durability, range, damage?, planting?
//TODO support other mods tools
//TODO infinite (creative) wand recipe, optional
//TODO drop items on wand merge craft
//TODO fix plants place, force samestate, needs air bug
//TODO support tags in allow/deny list
//TODO palette pattern mode
//TODO banner placement not working on sides

public class Wand {
    private static final int TOOL_DAMAGE_STOP = 5;
    public int x = 0;
    public int y = 0;
    public int z = 0;
    public int x1 = 0;
    public int y1 = 0;
    public int z1 = 0;
    public int x2 = 0;
    public int y2 = 0;
    public int z2 = 0;
    public int bb1_x = 0;
    public int bb1_y = 0;
    public int bb1_z = 0;
    public int bb2_x = 0;
    public int bb2_y = 0;
    public int bb2_z = 0;
    public int fill_nx = 0;
    public int fill_ny = 0;
    public int fill_nz = 0;
    private BlockPos p1 = null;
    private BlockPos p2 = null;
    //public boolean p2 = false;
    public BlockState p1_state = null;
    public boolean clear_p1 = true;
    public boolean clear_p2 = true;
    public HitResult lastHitResult = null;

    public boolean valid = false;

    public Player player;
    public Level level;
    public BlockState block_state;
    public BlockState offhand_state = null;
    Block offhand_block = null;
    public BlockPos pos;
    private Direction side = Direction.NORTH;
    public Direction lastPlayerDirection = Direction.NORTH;
    public Vec3 hit;
    public ItemStack wand_stack;
    private boolean restricted_destroy=false;
    private boolean claimDenied;
    public boolean unloadedChunkDenied;

    enum ToolType {
        PICKAXE,
        AXE,
        SHOVEL,
        HOE,
        SHEAR
    }

    static class WandTool {
        boolean empty = true;
        ItemStack tool = null;
        ToolType tooltype = null;
    }
    //ItemStack[] tools = new ItemStack[9 + 27];
    WandTool[] tools = new WandTool[9 + 27];
    int n_tools = 0;

    ItemStack offhand;
    ItemStack digger_item;
    //public int current_digger_item=-1;
    public int digger_item_slot = 0;
    public float y0 = 0.0f;
    public float block_height = 1.0f;
    boolean is_stair = false;
    boolean is_slab_top = false;
    boolean is_slab_bottom = false;
    public boolean is_shift_pressed = false;
    public boolean replace;
    public boolean destroy;
    public boolean use;
    boolean stop = false;
    ItemStack bucket = null;
    public boolean is_double_slab = false;
    public int grid_voxel_index = 0;


    boolean has_bucket = false;
    public boolean has_water_bucket = false;
    public boolean has_lava_bucket = false;
    public boolean has_powder_snow_bucket = false;
    public boolean has_empty_bucket = false;
    //?if >= 1.19 {
    boolean has_water_potion = false;
    //?}
    int send_sound = -1;
    boolean has_offhand = false;
    public boolean has_pickaxe = false;
    public boolean has_hoe = false;
    public boolean has_shovel = false;
    public boolean has_axe = false;
    public boolean has_shear = false;
    public boolean force_render = false;
    public boolean limit_reached = false;
    public WandProps.Plane plane = WandProps.Plane.XZ;
    public Direction.Axis axis = Direction.Axis.Y;
    public Rotation rotation;
    public Rotation block_rotation = Rotation.NONE;
    public WandProps.StateMode state_mode = WandProps.StateMode.CLONE;
    private boolean no_tool;
    private boolean damaged_tool;
    private boolean no_use_action;
    private String needed_tool = "";
    public boolean match_state = false;
    //public boolean even_circle=false;
    public boolean mine_to_inventory = true;
    public boolean stop_on_full_inventory = true;
    public boolean target_air = false;
    public int replace_mode = 1;
    public int reach_distance = 0;
    public boolean unbreakable = false;
    public boolean removes_water = false;
    public boolean removes_lava = false;
    public boolean can_blast = false;
    private boolean allow_wand_to_break = false;

    //Identifier adv_id=Identifier.fromNamespaceAndPath();

    public BlockPos getP1() {
        return p1;
    }

    public void setP1(BlockPos p1) {
        this.p1 = p1;
        //WandsMod.LOGGER.info("set p1 "+p1);
    }

    public BlockPos getP2() {
        return p2;
    }

    public void setP2(BlockPos p2) {
        this.p2 = p2;
        //WandsMod.LOGGER.info("set p2 "+p2);
    }
    public Direction getSide(){
        return this.side;
    }

    /**
     * Extends the bounding box to include the clicked block.
     * Moves whichever point (P1 or P2) defines the boundary on each axis.
     */
    public void extendBbox(BlockPos clickedPos) {
        if (p1 == null || p2 == null) return;

        int newP1x = p1.getX(), newP1y = p1.getY(), newP1z = p1.getZ();
        int newP2x = p2.getX(), newP2y = p2.getY(), newP2z = p2.getZ();
        int cx = clickedPos.getX(), cy = clickedPos.getY(), cz = clickedPos.getZ();

        // X axis
        int minX = Math.min(p1.getX(), p2.getX());
        int maxX = Math.max(p1.getX(), p2.getX());
        if (cx < minX) {
            if (p1.getX() <= p2.getX()) newP1x = cx; else newP2x = cx;
        } else if (cx > maxX) {
            if (p1.getX() >= p2.getX()) newP1x = cx; else newP2x = cx;
        }

        // Y axis
        int minY = Math.min(p1.getY(), p2.getY());
        int maxY = Math.max(p1.getY(), p2.getY());
        if (cy < minY) {
            if (p1.getY() <= p2.getY()) newP1y = cy; else newP2y = cy;
        } else if (cy > maxY) {
            if (p1.getY() >= p2.getY()) newP1y = cy; else newP2y = cy;
        }

        // Z axis
        int minZ = Math.min(p1.getZ(), p2.getZ());
        int maxZ = Math.max(p1.getZ(), p2.getZ());
        if (cz < minZ) {
            if (p1.getZ() <= p2.getZ()) newP1z = cz; else newP2z = cz;
        } else if (cz > maxZ) {
            if (p1.getZ() >= p2.getZ()) newP1z = cz; else newP2z = cz;
        }

        setP1(new BlockPos(newP1x, newP1y, newP1z));
        setP2(new BlockPos(newP2x, newP2y, newP2z));
        calc_pv_bbox(p1, p2);
    }

    /**
     * Returns the effective end position for 2-click modes.
     * ClientRender already applies INCSELBLOCK offset before calling do_or_preview,
     * so this method just returns pos directly.
     */
    public BlockPos getEffectiveEndPos() {
        return pos;
    }

    public enum Sounds {
        SPLASH {
            @Override
            public SoundEvent get_sound() {
                return SoundEvents.GENERIC_SPLASH;
            }
        },
        AXE_STRIP {
            @Override
            public SoundEvent get_sound() {
                //?if < 26.3 {
                return SoundEvents.AXE_STRIP;
                //?} else {
                /*return SoundEvents.AXE_STRIP.value();
                *///?}
            }
        },
        AXE_WAX_OFF {
            @Override
            public SoundEvent get_sound() {
                //?if < 26.3 {
                return SoundEvents.AXE_WAX_OFF;
                //?} else {
                /*return SoundEvents.AXE_WAX_OFF.value();
                *///?}
            }
        },
        AXE_SCRAPE {
            @Override
            public SoundEvent get_sound() {
                //?if < 26.3 {
                return SoundEvents.AXE_SCRAPE;
                //?} else {
                /*return SoundEvents.AXE_SCRAPE.value();
                *///?}
            }
        };

        public abstract SoundEvent get_sound();
    }

    public RandomSource random = RandomSource.create();
    public Palette palette = new Palette();
    public Map<Item, BlockAccounting> block_accounting = new HashMap<>();
    public BlockBuffer block_buffer = new BlockBuffer(WandsConfig.max_limit);
    public final UndoManager undoManager = new UndoManager();
    public Vector<CopyBuffer> copy_paste_buffer = new Vector<>();

    public final Pin pin = new Pin();

    // Palette cycle state
    public boolean paletteCycleActive = false;
    public int paletteCycleIndex = 0;

    // Blueprint / Paste tracking
    public int pasteRemainingBlocks = 0;
    public int pasteTotalBlocks = 0;

    public String getActiveBlueprintId() {
        if (this.player_data == null) return "";
        return Compat.getString(this.player_data, "ActiveBlueprint").orElse("");
    }

    public void setActiveBlueprintId(String id) {
        if (this.player_data == null) {
            this.player_data = new CompoundTag();
        }
        this.player_data.putString("ActiveBlueprint", id != null ? id : "");
        this.force_render = true;
    }

    public List<CopyBuffer> getActivePasteBuffer() {
        String activeId = getActiveBlueprintId();
        if (!activeId.isEmpty() && this.player != null) {
            InventoryManager.BlueprintEntry entry = InventoryManager.findBlueprintById(this.player, activeId);
            if (entry != null) {
                return net.nicguzzo.wands.items.BlueprintItem.getCopyBuffer(entry.stack);
            }
        }
        return this.copy_paste_buffer;
    }

    private final BlockPos.MutableBlockPos tmp_pos = new BlockPos.MutableBlockPos();
    InventoryManager inventory;
    public int MAX_COPY_VOL = WandsConfig.max_limit;
    public int radius = 0;

    public boolean preview;
    public boolean creative = true;
    public WandProps.Mode mode = null;
    public WandProps.Mode prevMode = null;  // Track previous mode to detect changes
    public boolean prnt = false;
    public int limit = WandsConfig.max_limit;
    public boolean slab_stair_bottom = true;
    static boolean once = true;

    WandMode[] modes = null;

    public boolean drop_on_player = true;

    public CompoundTag player_data;

    public Wand() {
        modes = new WandMode[WandProps.modes.length];
        for (int i = 0; i < modes.length; i++) {
            modes[i] = WandProps.modes[i].new_mode();
        }
        for (int i = 0; i < tools.length; i++) {
            tools[i] = new WandTool();
        }
        this.block_buffer.reset();
        this.clear(true);
    }

    public WandMode get_mode() {
        if (modes != null && mode != null)
            return modes[mode.ordinal()];
        else {
            return null;
        }
    }

    /** Returns true if the wand has state that clearing would reset (P1, P2, or pin). */
    public boolean hasClearableState() {
        return getP1() != null || getP2() != null || (pin.isSet() && pin.isPersistent());
    }

    public void clear(boolean force_clear_p1) {
        this.clear_p1 = WandProps.getFlag(wand_stack, WandProps.Flag.CLEAR_P1);
        if (force_clear_p1 || clear_p1) {
            setP1(null);
            p1_state = null;
        }
        if (clear_p2)
            setP2(null);
        valid = false;
        block_height = 1.0f;
        y0 = 0.0f;
        fill_nx = 0;
        fill_ny = 0;
        fill_nz = 0;
        //WandsMod.LOGGER.info("clear");
        /*if(player!=null)
            Compat.displayClientMessage(player,Compat.literal("wand cleared"),false);*/
    }

    public void do_or_preview(Player player, Level level, BlockState block_state, BlockPos pos, Direction side,
                              Vec3 hit, ItemStack wand_stack, WandItem wand_item,
                              boolean prnt) {
        if (!WandUtils.is_wand(wand_stack) || wand_item == null)
            return;
        this.limit = wand_item.limit;
        if (limit > WandsConfig.max_limit) {
            this.limit = WandsConfig.max_limit;
        }
        this.restricted_destroy=false;
        this.claimDenied = false;
        this.unloadedChunkDenied = false;
        this.unbreakable = wand_item.unbreakable;
        this.removes_water = wand_item.removes_water;
        this.removes_lava = wand_item.removes_lava;
        this.can_blast = wand_item.can_blast;
        this.replace = WandProps.getAction(wand_stack) == WandProps.Action.REPLACE;
        this.destroy = WandProps.getAction(wand_stack) == WandProps.Action.DESTROY;
        this.use = WandProps.getAction(wand_stack) == WandProps.Action.USE;
        this.replace_mode = (!replace && !destroy && !use) ? WandProps.getVal(wand_stack, WandProps.Value.REPLACE_MODE) : 1;
        this.target_air = WandProps.getFlag(wand_stack, WandProps.Flag.TARGET_AIR);
        if ((destroy || replace) && WandsMod.config.disable_destroy_replace) {
            destroy = false;
            replace = false;
            WandProps.forceAction(wand_stack, WandProps.Action.PLACE);

        }
        this.player = player;
        this.level = level;
        this.block_state = block_state;
        this.pos = pos;
        this.side = side;
        this.hit = hit;
        this.wand_stack = wand_stack;
        this.prnt = prnt;
        if (this.player == null || this.level == null || this.pos == null
                || this.side == null || this.hit == null || this.wand_stack == null) {
            return;
        }
        creative = Compat.is_creative(player);
        check_advancements();
        WandProps.Mode newMode = WandProps.getMode(wand_stack);
        // Clear buffer and selection when mode changes
        if (prevMode != null && prevMode != newMode) {
            block_buffer.reset();
            clear(true);
            pin.clear();
        }
        prevMode = newMode;
        mode = newMode;
        axis = WandProps.getAxis(wand_stack);
        plane = WandProps.getPlane(wand_stack);
        rotation = WandProps.getRotation(wand_stack);
        block_rotation = WandProps.getBlockRotation(wand_stack);
        state_mode = WandProps.getStateMode(wand_stack);
        slab_stair_bottom = WandProps.getFlag(wand_stack, WandProps.Flag.STAIRSLAB);
        match_state = WandProps.getFlag(wand_stack, WandProps.Flag.MATCHSTATE);
        inventory = new InventoryManager(Compat.get_inventory(player));
        y0 = 0.0f;
        block_height = 1.0f;
        is_slab_top = false;
        is_double_slab = false;
        is_slab_bottom = false;
        is_stair = false;
        preview = level.isClientSide();
        offhand_state = null;
        stop = false;
        radius = 0;
        limit_reached = false;
        send_sound = -1;
        random.setSeed(palette.seed);
        palette.random.setSeed(palette.seed);
        reach_distance = WandProps.getVal(wand_stack, WandProps.Value.REACH_DISTANCE);

        // Copy and Paste modes don't need block_state - Copy calculates bbox from positions,
        // Paste uses copy_paste_buffer for block states
        boolean needsBlockState = mode != Mode.COPY && mode != Mode.PASTE;
        if ((needsBlockState && block_state == null) || pos == null || side == null || level == null || player == null || hit == null || wand_stack == null) {
            return;
        }

        if (once) {
            once = false;
            WandsMod.config.generate_lists();
        }
        boolean is_copy_paste = mode == Mode.COPY || mode == Mode.PASTE;

        valid = false;


        offhand_block = null;
        offhand = player.getOffhandItem();
        has_offhand = false;
        has_hoe = false;
        has_shovel = false;
        has_axe = false;
        update_tools();
        if (offhand != null && WandUtils.is_shulker(offhand)) {
            offhand = null;
        }
        if (offhand != null && WandUtils.is_magicbag(offhand)) {
            ItemStack bag_item = MagicBagItem.getItem(offhand, level);
            int total = MagicBagItem.getTotal(offhand);
            if (!bag_item.isEmpty() && total > 0) {
                offhand_block = Block.byItem(bag_item.getItem());
                if (offhand_block != Blocks.AIR) {
                    has_offhand = true;
                }
            }
            offhand = null;
        }
        palette.item = null;
        palette.has_palette = false;
        has_bucket = false;
        has_water_bucket = false;
        has_lava_bucket = false;
        has_powder_snow_bucket = false;
        has_empty_bucket = false;
        if (offhand != null && offhand.getItem() instanceof PaletteItem) {
            palette.item = offhand;
            palette.has_palette = true;
            // Warn if gradient mode won't have an effect with current wand mode
            if (!level.isClientSide() && PaletteItem.getMode(offhand) == PaletteItem.PaletteMode.GRADIENT) {
                boolean gradientWorks = mode == Mode.FILL || mode == Mode.SPHERE ||
                    mode == Mode.BOX || mode == Mode.ROCK || mode == Mode.LINE;
                if (!gradientWorks) {
                    Compat.displayClientMessage(player,Compat.translatable("wands.message.gradient_no_effect"), true);
                }
            }
        }
        detect_bucket();
        has_water_potion = use && offhand != null && offhand.getItem() instanceof PotionItem
                && WandUtils.hasWaterPotion(offhand);
        if (!creative && ((has_water_bucket && mode != Mode.COPY) || has_water_potion)) {
            inventory.n_water_buckets_in_inventory = inventory.countWaterBuckets();
            if (has_water_potion && inventory.n_water_buckets_in_inventory < 2) {
                has_water_potion = false;
                if (!preview) {
                    Compat.displayClientMessage(player,Compat.translatable("wands.message.need_water_buckets").withStyle(ChatFormatting.RED), false);
                }
                return;
            }
        }
        boolean has_torch = false;
        if (offhand != null) {
            offhand_block = Block.byItem(offhand.getItem());
            if (offhand_block != Blocks.AIR) {
                has_offhand = true;
            }
            has_torch = offhand_block instanceof TorchBlock;
        }
        if (offhand != null && !offhand.isEmpty() && !palette.has_palette && !has_bucket /*&& !destroy*/) {

        //?if  >= 1.20.5 {
            if (offhand.get(DataComponents.CUSTOM_DATA) != null)
        //?}else{
            /*if (offhand.getTag() != null)
        *///?}
            {
                offhand = null;
                has_offhand = false;
                offhand_block = null;
                //return;
            }
            if (offhand != null && !offhand.isStackable() && !has_water_potion) {
                offhand = null;
                has_offhand = false;
                offhand_block = null;
            }
            if (destroy && has_torch) {
                offhand = null;
                has_offhand = false;
                offhand_block = null;
            }
        }
        block_accounting.clear();
        if (palette.has_palette) {
            palette.update_palette(block_accounting, level);
        }

        if (!palette.has_palette && !has_bucket) {
            if (offhand_block != null && Blocks.AIR != offhand_block) {
                offhand_state = offhand_block.defaultBlockState();
            }
        }
        if (replace && (mode != Mode.PASTE) && !palette.has_palette && (Blocks.AIR == offhand_block || offhand_block == null)) {
            valid = false;
            if (!preview) {
                Compat.displayClientMessage(player,Compat.translatable("wands.message.need_offhand_block").withStyle(ChatFormatting.RED), false);
            }
            return;
        }
        inventory.update_inv_aux();
        inventory.resetBlocksSentToInv();
        // Modes may return early with no targets. Only the client reuses a preview.
        if (!preview) block_buffer.reset();
        //process the current mode
        int m = mode.ordinal();
        if ( m < modes.length && modes[m] != null) {
            modes[m].place_in_buffer(this);
        }

        // Set block_state to the fluid AFTER modes have used the original block_state
        // for neighbour matching, then override all buffer entries with the fluid state.
        setup_bucket_block_state();
        override_buffer_for_bucket();

        // Notify player when keep-start is active but mode and action have nothing to do
        if (!preview && block_buffer.get_length() == 0
                && !unloadedChunkDenied
                && !WandProps.getFlag(wand_stack, WandProps.Flag.CLEAR_P1)
                && mode != Mode.COPY && mode != Mode.BLAST) {
            Compat.displayClientMessage(player,
                Compat.translatable("wands.message.shape_complete",
                    Compat.translatable(WandProps.getAction(wand_stack).toString()),
                    Compat.translatable(mode.toString())),
                true);
        }

        // Copy mode uses global limit; Paste mode uses wand tier limit so incremental pasting works
        int effectiveLimit = (mode == Mode.COPY) ? WandsConfig.max_limit : limit;

        if (!preview) {
            boolean materialAction = !destroy && !use && mode != Mode.COPY && mode != Mode.BLAST;
            if (materialAction) {
                preparePlacementMaterials(effectiveLimit);
            }
            if (!creative && (mode == Mode.BLAST || (materialAction && !has_water_bucket && !has_empty_bucket))) {
                inventory.accountMaterials(this, false);
                if (materialAction && !has_bucket) inventory.countExternalMaterials(this);
                block_accounting.forEach((item, count) -> {
                    if (count.needed > count.available()) {
                        Compat.displayClientMessage(player, Compat.translatable("wands.message.material_shortage",
                                Compat.translatable(item.getDescriptionId()), count.available(), count.needed)
                                .withStyle(ChatFormatting.RED), false);
                    }
                });
            }
            undoManager.beginAction();
            if (limit_reached && mode != Mode.VEIN) {
                Compat.displayClientMessage(player, Compat.translatable("wands.message.wand_limit_reached")
                        .withStyle(ChatFormatting.RED), false);
            }
            float initialXpProgress = player.experienceProgress;
            int initialXpLevel = player.experienceLevel;
            int placed = 0;
            no_use_action = false;

            // DO ACTIONS - process blocks that have matching tools, skip others
            {
                AABB bb = player.getBoundingBox();
                if (mode != Mode.COPY) {
                    for (int a = 0; a < block_buffer.get_length() && a < effectiveLimit; a++) {
                        tmp_pos.set(block_buffer.buffer_x[a], block_buffer.buffer_y[a], block_buffer.buffer_z[a]);
                        if (!destroy && !has_bucket && !use) {
                            if (bb.intersects(tmp_pos.getX(), tmp_pos.getY(), tmp_pos.getZ(), tmp_pos.getX() + 1, tmp_pos.getY() + 1, tmp_pos.getZ() + 1)) {
                                continue;
                            }
                            boolean pp = false;
                            for (Player pl : Compat.player_level(player).players()) {
                                if (pl.getBoundingBox().intersects(tmp_pos.getX(), tmp_pos.getY(), tmp_pos.getZ(), tmp_pos.getX() + 1, tmp_pos.getY() + 1, tmp_pos.getZ() + 1)) {
                                    pp = true;
                                    break;
                                }
                            }
                            if (pp) {
                                continue;
                            }
                        }
                        Item item = block_buffer.item[a];
                        BlockAccounting pa = null;
                        if (item != null) {
                            pa = block_accounting.get(item);
                        }
                        boolean needsMaterials = !destroy && !use && !creative && !has_empty_bucket && !has_water_bucket;
                        if (destroy || use || creative || has_empty_bucket ||
                                (has_water_bucket && inventory.n_water_buckets_in_inventory > 0) ||
                                (pa != null && pa.placed < pa.available())) {
                            if (place_block(tmp_pos, block_buffer.state[a], item, needsMaterials ? pa : null)) {
                                placed++;
                            }
                        }
                        if (stop) {
                            break;
                        }
                    }
                    if (this.restricted_destroy){
                        Compat.displayClientMessage(player,Compat.translatable("wands.message.offhand_restricts_destroy").withStyle(ChatFormatting.RED), true);
                    }
                }
                modes[m].action(this);

                undoManager.finishAction(level);
                inventory.remove_from_inventory(this, placed);
                player.inventoryMenu.broadcastChanges();
                if (initialXpProgress != player.experienceProgress || initialXpLevel != player.experienceLevel) {
                    ((ServerPlayer) player).connection.send(new ClientboundSetExperiencePacket(
                            player.experienceProgress, player.totalExperience, player.experienceLevel));
                }
            }
            //System.out.println("placed " + placed);
            // Use action produced no results: check the clicked block for warnings
            if (use && placed == 0 && !no_tool && !damaged_tool && !creative && WandUtils.isChunkLoaded(level, pos)) {
                BlockState clickedState = level.getBlockState(pos);
                if (!WandUtils.has_use_action(clickedState) && !can_shear(clickedState)) {
                    no_use_action = true;
                } else if (!can_destroy_or_use(clickedState, false)) {
                    no_tool = true;
                    needed_tool = (use || n_tools > 0) ? getNeededToolType(clickedState) : "";
                }
            }
            if (no_use_action && placed == 0) {
                Compat.displayClientMessage(player,Compat.translatable("wands.message.no_use_action").withStyle(ChatFormatting.RED), true);
                no_use_action = false;
            }
            if ((placed > 0) || (no_tool || damaged_tool)) {
                if (inventory.getBlocksSentToInv() > 0) {
                    Compat.player_level(player).playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.2f, ((player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.7f + 1.0f) * 2.0f);
                }
                ItemStack is = ItemStack.EMPTY;
                if (!no_tool && !damaged_tool) {
                    if (p1_state != null) {
                        is = p1_state.getBlock().asItem().getDefaultInstance();
                    } else {
                        if (block_state != null) {
                            is = block_state.getBlock().asItem().getDefaultInstance();
                        }
                    }
                }
                if (mode == Mode.PASTE && placed > 0 && !WandsMod.config.disable_info_messages) {
                    int rem = Math.max(0, pasteRemainingBlocks - placed);
                    if (rem > 0) {
                        Compat.displayClientMessage(player, Compat.literal("Pasted " + placed + " blocks (" + rem + " remaining)"), true);
                    } else if (pasteTotalBlocks > 0) {
                        Compat.displayClientMessage(player, Compat.literal("Paste complete! (" + placed + " placed)"), true);
                    }
                }
                if (!is.isEmpty()) {
                    Networking.SendSndPacket((ServerPlayer) player,pos, destroy, is, send_sound);

                }
                if (no_tool || damaged_tool) {
                    Networking.SendToastPacket((ServerPlayer) player,no_tool, damaged_tool, needed_tool);
                }
                no_tool = false;
                damaged_tool = false;
                needed_tool = "";
            }
            if (claimDenied) {
                Compat.displayClientMessage(player, Compat.translatable("wands.message.claimed_chunk").withStyle(ChatFormatting.RED), true);
            }
            if (unloadedChunkDenied) {
                Compat.displayClientMessage(player, Compat.translatable("wands.message.unloaded_chunks").withStyle(ChatFormatting.RED), true);
            }
        }
        // Clear P1/P2 after placement, but Copy mode keeps them for bbox extension
        if (getP2() != null && !(mode == WandProps.Mode.COPY && preview)) {
            setP1(null);
            setP2(null);
            valid = false;
        }
    }

    /** Inspects offhand for bucket items and sets bucket type flags. */
    private void detect_bucket() {
        if (offhand != null && (offhand.getItem() instanceof BucketItem || offhand.getItem() == Items.POWDER_SNOW_BUCKET)) {
            if (mode != Mode.DIRECTION) {
                // Show action bar message if bucket overrides destroy/replace (server-side only)
                if (!level.isClientSide() && (this.destroy || this.replace)) {
                    Compat.displayClientMessage(player,Compat.translatable("wands.message.bucket_blocks_destroy"), true);
                }
                bucket = offhand;
                has_bucket = true;
                has_powder_snow_bucket = bucket.getItem() == Items.POWDER_SNOW_BUCKET;
                has_empty_bucket = !has_powder_snow_bucket && bucket.isStackable();
                if (!has_empty_bucket && !has_powder_snow_bucket) {
                    has_water_bucket = bucket.getItem().equals(Fluids.WATER.getBucket());
                    if (!has_water_bucket) {
                        has_lava_bucket = bucket.getItem().equals(Fluids.LAVA.getBucket());
                    }
                }
                this.replace = false;
                this.destroy = false;
                this.use = false;
            }
        }
    }

    private boolean canConvertToMud(BlockState state) {
        //?if < 26.3 {
        return use && has_water_potion && state.is(BlockTags.CONVERTABLE_TO_MUD);
        //?} else {
        /*return use && has_water_potion && state.is(BlockTags.CONVERTIBLE_TO_MUD);
        *///?}
    }

    /** Maps bucket type to the corresponding block_state for preview and placement. */
    private void setup_bucket_block_state() {
        if (has_bucket) {
            if (has_water_bucket) {
                block_state = Blocks.WATER.defaultBlockState();
            } else if (has_lava_bucket) {
                block_state = Blocks.LAVA.defaultBlockState();
            } else if (has_powder_snow_bucket) {
                block_state = Blocks.POWDER_SNOW.defaultBlockState();
            } else if (has_empty_bucket) {
                block_state = Blocks.AIR.defaultBlockState();
            }
        }
    }

    /** Overrides all buffer block states for bucket modes after place_in_buffer. */
    private void override_buffer_for_bucket() {
        if (has_water_bucket || has_lava_bucket || has_powder_snow_bucket || has_empty_bucket) {
            int len = block_buffer.get_length();
            for (int a = 0; a < len; a++) {
                block_buffer.state[a] = block_state;
                if(has_water_bucket) {
                    block_buffer.item[a]=Items.WATER_BUCKET;
                }
                if(has_lava_bucket) {
                    block_buffer.item[a]=Items.LAVA_BUCKET;
                }
                if(has_powder_snow_bucket) {
                    block_buffer.item[a]=Items.POWDER_SNOW_BUCKET;
                }
            }
        }
    }

    private void preparePlacementMaterials(int limit) {
        for (int i = 0; i < block_buffer.get_length() && i < limit; i++) {
            BlockState state = block_buffer.state[i];
            Item item = block_buffer.item[i];
            if (state == null || item == null) continue;
            BlockPos pos = block_buffer.get(i);
            if (!WandUtils.isChunkLoaded(level, pos)) {
                block_buffer.state[i] = null;
                block_buffer.item[i] = null;
                continue;
            }
            BlockState existing = level.getBlockState(pos);
            if (!has_bucket && !replace && replace_mode != 2 && !can_place(existing, pos)) {
                block_buffer.state[i] = null;
                block_buffer.item[i] = null;
                continue;
            }
            if (!creative && !has_empty_bucket && !has_water_bucket) {
                BlockPos targetPos = pos;
                BlockState resolved = state;
                if (!has_bucket) {
                    if (state.getBlock() instanceof SnowLayerBlock) {
                        BlockState below = level.getBlockState(pos.below());
                        if (below.getBlock() instanceof SnowLayerBlock && below.getValue(SnowLayerBlock.LAYERS) < 8) {
                            targetPos = pos.below();
                            existing = below;
                            resolved = state.setValue(SnowLayerBlock.LAYERS, below.getValue(SnowLayerBlock.LAYERS) + 1);
                        }
                    }
                    resolved = resolvePlacementState(targetPos, resolved);
                    if (resolved == null) continue;
                }
                boolean needsReplace = (replace_mode == 2) && !existing.isAir() && !replace_fluid(existing);
                boolean breaksExisting = (replace || needsReplace) && !existing.isAir();
                block_accounting.computeIfAbsent(item, ignored -> new BlockAccounting()).needed += placementCost(existing, resolved, breaksExisting);
            }
        }
    }

    private int placementCost(BlockState existing, BlockState target, boolean breaksExisting) {
        int cost = materialCost(target);
        if (!breaksExisting && !has_bucket && existing != null && target != null && existing.is(target.getBlock())) {
            int existingCost = materialCost(existing);
            if (cost > existingCost) {
                return cost - existingCost;
            }
        }
        return cost;
    }

    private int materialCost(BlockState state) {
        if (state != null && !has_bucket) {
            Block blk = state.getBlock();
            if (blk instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE) return 2;
            if (blk instanceof SnowLayerBlock) return state.getValue(SnowLayerBlock.LAYERS);
            if (blk instanceof CandleBlock) return state.getValue(CandleBlock.CANDLES);
            if (blk instanceof SeaPickleBlock) return state.getValue(SeaPickleBlock.PICKLES);
            if (blk instanceof TurtleEggBlock) return state.getValue(TurtleEggBlock.EGGS);
            //?if >= 1.21.5 {
            if (blk instanceof SegmentableBlock seg) return state.getValue(seg.getSegmentAmountProperty());
            //?} else {
            /*if (blk instanceof PinkPetalsBlock) return state.getValue(PinkPetalsBlock.AMOUNT);
            *///?}
            if (blk instanceof MultifaceBlock) return Math.max(1, MultifaceBlock.availableFaces(state).size());
        }
        return 1;
    }

    public void skip() {
        int skip_probability = WandProps.getVal(wand_stack, WandProps.Value.SKIPBLOCK);
        if (skip_probability > 0) {
            for (int a = 0; a < block_buffer.get_length(); a++) {
                int r = random.nextInt(100);
                boolean skip = (r >= skip_probability);
                if (!skip) {
                    block_buffer.state[a] = null;
                }
            }
        }
    }

    public void calc_pv_bbox(BlockPos bp1, BlockPos bp2) {
        x1 = bp1.getX() - pos.getX();
        y1 = bp1.getY() - pos.getY();
        z1 = bp1.getZ() - pos.getZ();
        x2 = bp2.getX() - pos.getX();
        y2 = bp2.getY() - pos.getY();
        z2 = bp2.getZ() - pos.getZ();
        if (!bp1.equals(bp2)) {
            if (x1 >= x2) {
                x1 += 1;
                bb1_x = x2;
                bb2_x = x1;
            } else {
                x2 += 1;
                bb1_x = x1;
                bb2_x = x2;
            }
            if (y1 >= y2) {
                y1 += 1;
                bb1_y = y2;
                bb2_y = y1;
            } else {
                y2 += 1;
                bb1_y = y1;
                bb2_y = y2;
            }
            if (z1 >= z2) {
                z1 += 1;
                bb1_z = z2;
                bb2_z = z1;
            } else {
                z2 += 1;
                bb1_z = z1;
                bb2_z = z2;
            }
        } else {
            x2 = x1 + 1;
            y2 = y1 + 1;
            z2 = z1 + 1;
            bb1_x = x1;
            bb1_y = y1;
            bb1_z = z1;
            bb2_x = x2;
            bb2_y = y2;
            bb2_z = z2;
        }

        //valid = true;
    }

    public BlockState rotate_mirror(BlockState st, int mirroraxis) {
        switch (mirroraxis) {
            case 1:
                if (rotation == Rotation.NONE || rotation == Rotation.CLOCKWISE_180) {
                    return st.mirror(Mirror.FRONT_BACK).rotate(this.rotation);
                } else {
                    return st.mirror(Mirror.FRONT_BACK).rotate(this.rotation.getRotated(Rotation.CLOCKWISE_180));
                }
            case 2:
                if (rotation == Rotation.NONE || rotation == Rotation.CLOCKWISE_180) {
                    return st.mirror(Mirror.FRONT_BACK).rotate(this.rotation.getRotated(Rotation.CLOCKWISE_180));
                } else {
                    return st.mirror(Mirror.FRONT_BACK).rotate(this.rotation);
                }
            default:
                return st.rotate(this.rotation);
        }
    }

    public BlockState get_state(int y, BlockState state_behind_block) {
        return get_state(pos.getX(), y, pos.getZ(), state_behind_block);
    }

    public BlockState get_state(int x, int y, int z, BlockState state_behind_block) {
        BlockState st = block_state;
        BlockPos bp = new BlockPos(x, y, z);
        if (palette.has_palette) {
            int min_y = Compat.isInsideBuildHeight(level,block_buffer.min_y) ? block_buffer.min_y : 0;
            int max_y = Compat.isInsideBuildHeight(level,block_buffer.max_y) ? block_buffer.max_y : 0;

            st = palette.get_state(this, min_y, max_y, bp, y);
        } else {
            if (offhand_state != null && !offhand_state.isAir()) {

                if (state_mode == WandProps.StateMode.CLONE && state_behind_block != null) {
                    return offhand_state.getBlock().withPropertiesOf(state_behind_block);
                } else {
                    st = offhand_state;
                }
            } else {
                if (mode == Mode.FILL || mode == Mode.LINE || mode == Mode.CIRCLE || mode == Mode.SPHERE) {
                    if (p1_state != null)
                        st = p1_state;
                }else{
                    if( state_mode== WandProps.StateMode.CLONE && state_behind_block!=null){
                        return state_behind_block;
                    }
                }
            }
            if (!destroy && !use) {
                st = state_for_placement(st, bp);
            }
        }

        return st;
    }

    public Item get_item(BlockState state) {
        if (state != null) {
            return state.getBlock().asItem();
        }
        return null;
    }

    private BlockPlaceContext placementContext(BlockState st, BlockPos bp) {
        BlockPos target = bp != null ? bp : pos;
        Vec3 clickLoc = new Vec3(
                target.getX() + (hit.x - Math.floor(hit.x)),
                target.getY() + (hit.y - Math.floor(hit.y)),
                target.getZ() + (hit.z - Math.floor(hit.z))
        );
        BlockHitResult hit_res = new BlockHitResult(clickLoc, side, target, true);
        return new ReplaceClickedContext(level, player, st.getBlock().asItem().getDefaultInstance(), hit_res);
    }

    private BlockState resolvePlacementState(BlockPos blockPos, BlockState state) {
        if (state == null) return null;
        Block blk = state.getBlock();
        if (blk instanceof CrossCollisionBlock || blk instanceof DoorBlock) {
            BlockHitResult hit_res = new BlockHitResult(
                    new Vec3(blockPos.getX() + 0.5, blockPos.getY() + 1.0, blockPos.getZ() + 0.5),
                    side, blockPos, true);
            BlockPlaceContext pctx = new ReplaceClickedContext(level, player, blk.asItem().getDefaultInstance(), hit_res);
            state = blk.getStateForPlacement(pctx);
            if (state == null) return null;
        }
        return state_for_placement(state, blockPos);
    }

    private static final class ReplaceClickedContext extends BlockPlaceContext {
        private ReplaceClickedContext(Level level, Player player, ItemStack stack, BlockHitResult hitResult) {
            super(level, player, InteractionHand.OFF_HAND, stack, hitResult);
            this.replaceClicked = true;
        }
    }

    BlockState state_for_placement(BlockState st, BlockPos bp) {

        if (mode == Mode.PASTE)
            return st;
        Block blk = st.getBlock();
        if (blk instanceof CropBlock) {
            return creative ? st : blk.defaultBlockState();
        }
        if (blk instanceof LeavesBlock) {
            return blk.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        }
        if (blk instanceof WallBlock || blk instanceof CrossCollisionBlock) {
            return blk.getStateForPlacement(placementContext(st, bp));
        }
        switch (state_mode) {
            case TARGET: {
                return blk.getStateForPlacement(placementContext(st, bp));
            }
            case APPLY:
            case APPLY_FLIP:
                if (blk instanceof SlabBlock) {
                    SlabType slab_type;
                    if (state_mode == WandProps.StateMode.APPLY) {
                        slab_type = SlabType.TOP;
                    } else {
                        slab_type = SlabType.BOTTOM;
                    }
                    return blk.defaultBlockState().setValue(SlabBlock.TYPE, slab_type);

                } else {
                    if (blk instanceof StairBlock) {
                        Half h;
                        if (state_mode == WandProps.StateMode.APPLY) {
                            h = Half.BOTTOM;
                        } else {
                            h = Half.TOP;
                        }
                        return blk.defaultBlockState().setValue(StairBlock.HALF, h).rotate(block_rotation);

                    } else {
                        if (blk instanceof RotatedPillarBlock) {
                            return blk.defaultBlockState().setValue(RotatedPillarBlock.AXIS, this.axis);
                        } else {
                            return blk.getStateForPlacement(placementContext(st, bp));
                        }
                    }
                }
            case CLONE: {
                //return st.getBlock().withPropertiesOf(st);
            }
        }
        return st;
    }

    private void recordUndo(BlockPos pos, BlockSnapshot before) {
        if (before != null) recordUndo(pos, before, null, null);
    }

    private void recordUndo(BlockPos pos, BlockSnapshot before, BlockPos partnerPos, BlockSnapshot partnerBefore) {
        var block = new UndoManager.Edit(pos, before, BlockSnapshot.capture(level, pos));
        var doorPartner = partnerPos == null ? null
                : new UndoManager.Edit(partnerPos, partnerBefore, BlockSnapshot.capture(level, partnerPos));
        undoManager.record(block, doorPartner, WandProps.getAction(wand_stack).toString(), mode.toString());
    }

    private BlockPos doorPartnerForEdit(BlockPos pos, BlockState before, BlockState target) {
        if (target.getBlock() instanceof DoorBlock) return pos.above();
        if (!(before.getBlock() instanceof DoorBlock)) return null;
        DoubleBlockHalf half = before.getValue(DoorBlock.HALF);
        BlockPos partner = half == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        BlockState other = level.getBlockState(partner);
        return other.is(before.getBlock()) && other.getValue(DoorBlock.HALF) != half ? partner : null;
    }

    public void validate_buffer() {
        valid = (block_buffer.get_length() > 0) && block_buffer.get_length() <= this.limit;
        if (!preview && block_buffer.get_length() > this.limit) {
            limit_reached = true;
        }
    }

    public void fill(BlockPos from, BlockPos to, boolean hollow, int xskip, int yskip, int zskip) {
        int xs = from.getX();
        int xe = to.getX();
        int ys = from.getY();
        int ye = to.getY();
        int zs = from.getZ();
        int ze = to.getZ();
        int ox = (xs >= xe) ? -1 : 1;
        int oy = (ys >= ye) ? -1 : 1;
        int oz = (zs >= ze) ? -1 : 1;
        long nx = Math.abs((long) xe - (long) xs);
        long ny = Math.abs((long) ye - (long) ys);
        long nz = Math.abs((long) ze - (long) zs);
        int maxBlocks = Math.min(this.limit, WandsConfig.max_limit);
        int ll = 0;
        block_buffer.reset();
        // Pre-set min/max Y for gradient palette mode
        block_buffer.min_y = Math.min(ys, ye);
        block_buffer.max_y = Math.max(ys, ye);
        fill_nx = (int) Math.min(nx, Integer.MAX_VALUE);
        fill_ny = (int) Math.min(ny, Integer.MAX_VALUE);
        fill_nz = (int) Math.min(nz, Integer.MAX_VALUE);
        if (maxBlocks <= 0) {
            return;
        }
        long xStep = Math.max(1L, (long) xskip + 1L);
        long yStep = Math.max(1L, (long) yskip + 1L);
        long zStep = Math.max(1L, (long) zskip + 1L);
        long maxAxis = Math.max((long) WandsConfig.max_limit, 4096L);
        if ((nx / xStep + 1) > maxAxis || (ny / yStep + 1) > maxAxis || (nz / zStep + 1) > maxAxis) {
            limit_reached = true;
            return;
        }
        Direction.Axis axis = Direction.Axis.Y;
        switch (this.plane) {
            case XY -> axis = Direction.Axis.Z;
            case YZ -> axis = Direction.Axis.X;
        }
        long maxScan = Math.max((long) maxBlocks * 64L, 262_144L);
        long scanned = 0;
        outer:
        for (long z0 = 0; z0 <= nz; z0 += zStep) {
            int z = (int) (zs + z0 * oz);
            for (long y0 = 0; y0 <= ny; y0 += yStep) {
                int y = (int) (ys + y0 * oy);
                if (level.isOutsideBuildHeight(y)) {
                    continue;
                }
                if (hollow && axis == Direction.Axis.X && z != zs && z != ze && y != ys && y != ye) {
                    continue;
                }
                boolean xEdgesOnly = hollow && (
                        (axis == Direction.Axis.Y && z != zs && z != ze) ||
                        (axis == Direction.Axis.Z && y != ys && y != ye));
                if (xEdgesOnly) {
                    if (add_to_buffer(xs, y, z, null)) {
                        if (++ll >= maxBlocks) break outer;
                    }
                    if (++scanned >= maxScan) {
                        limit_reached = true;
                        break outer;
                    }
                    if (xs != xe && (nx % xStep) == 0) {
                        if (add_to_buffer(xe, y, z, null)) {
                            if (++ll >= maxBlocks) break outer;
                        }
                        if (++scanned >= maxScan) {
                            limit_reached = true;
                            break outer;
                        }
                    }
                    continue;
                }
                for (long x0 = 0; x0 <= nx; x0 += xStep) {
                    int x = (int) (xs + x0 * ox);
                    if (add_to_buffer(x, y, z, null)) {
                        if (++ll >= maxBlocks) break outer;
                    }
                    if (++scanned >= maxScan) {
                        limit_reached = true;
                        break outer;
                    }
                }
            }
        }
        skip();
    }

    void hurt_main_hand(ItemStack stack) {
        if (!this.unbreakable) {
            //?if >= 1.21 {
            stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            //?}else{
            
            /*stack.hurtAndBreak(1, player, (Consumer<LivingEntity>) ((p) -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND)));
            
            *///?}
        }
    }

    void hurt_tool(ItemStack stack, int tool_slot) {
        //?if >= 1.21 {
            stack.hurtAndBreak(1, player, EquipmentSlot.OFFHAND);
        //?}else{
        
            /*stack.hurtAndBreak(1, player, (Consumer<LivingEntity>) ((p) -> p.broadcastBreakEvent(InteractionHand.OFF_HAND)));
        
        *///?}
    }

    public boolean skipsEmptyPasteTarget(BlockState existing) {
        return replace && !target_air && existing.isAir();
    }

    boolean place_block(BlockPos block_pos, BlockState state, Item material, BlockAccounting pa) {
        boolean placed = false;
        if (state == null) {
            //log("state is null");
            return false;
        }
        if (!WandUtils.isChunkLoaded(level, block_pos)) {
            unloadedChunkDenied = true;
            return false;
        }
        if (mode == Mode.PASTE && skipsEmptyPasteTarget(level.getBlockState(block_pos))) return false;
        Block blk = state.getBlock();
        boolean addingSnow = false;
        if (!destroy && !use && blk instanceof SnowLayerBlock) {
            BlockState below = level.getBlockState(block_pos.below());
            if (below.getBlock() instanceof SnowLayerBlock && below.getValue(SnowLayerBlock.LAYERS) < 8) {
                block_pos = block_pos.below();
                state = state.setValue(SnowLayerBlock.LAYERS, below.getValue(SnowLayerBlock.LAYERS) + 1);
                addingSnow = true;
            }
        }
        if (WandsConfig.denied.contains(blk)) {
            //WandsMod.log("block ("+blk+") is in the denied list",true);
            return false;
        }
        BlockState st = level.getBlockState(block_pos);
        boolean needs_replace = (replace_mode == 2) && !st.isAir() && !replace_fluid(st);
        boolean breaksExisting = destroy || ((replace || needs_replace) && !st.isAir());
        int cost = 0;
        int externalCost = 0;
        if (!destroy && !use) {
            if (!has_bucket) {
                state = resolvePlacementState(block_pos, state);
                if (state == null) return false;
            }
            if (pa != null) {
                cost = placementCost(st, state, breaksExisting);
                if (cost > pa.available() - pa.placed) return false;
                externalCost = (int) Math.max(0, cost - (pa.in_player - pa.placed));
            }
        }
        ClaimDispatch.Action action = ClaimDispatch.Action.PLACE;
        if (destroy || has_empty_bucket) {
            action = ClaimDispatch.Action.BREAK;
        } else if (use || (!addingSnow && !st.isAir() && (replace || replace_mode == 2 || !st.canBeReplaced()))) {
            action = ClaimDispatch.Action.REPLACE;
        }
        if (!ClaimDispatch.canChange((ServerLevel) level, block_pos, player, st, action, destroy || use || has_empty_bucket ? null : state)) {
            claimDenied = true;
            return false;
        }
        Block actual_blk = st.getBlock();
        if (WandsConfig.denied.contains(actual_blk)) {
            //WandsMod.log("actual block ("+actual_blk+") is in the denied list",true);
            return false;
        }
        if (destroy && (mode != Mode.VEIN) && has_offhand && offhand_block != null && offhand_block != st.getBlock()) {
            // Action bar message: offhand block restricts destroy to matching blocks only
            //TODO: set a flag an send messsage only once at the end
            restricted_destroy=true;
            return false;
        }
        if (!destroy && !use && ClaimDispatch.placesOtherHalf(state)) {
            // Preflight both positions before Survival replacement destroys the old block.
            if (!ClaimDispatch.canPlaceOtherHalf((ServerLevel) level, block_pos, player, state)) {
                claimDenied = true;
                return false;
            }
        }

        float blocksPerXp = WandsMod.config.blocks_per_xp;
        double xpCost = !creative && blocksPerXp > 0 ? 1.0 / blocksPerXp : 0;
        boolean _can_destroy = creative;
        no_tool = false;
        boolean _tool_would_break = false;
        boolean _wand_would_break = wand_would_break();
        Runnable poweredMining = null;
        if (!creative) {
            if (has_water_bucket && inventory.n_water_buckets_in_inventory < 1 ){
                return false;
            }
            if (_wand_would_break) {
                damaged_tool = true;
                return false;
            }
            if (breaksExisting) {
                BlockState target = destroy ? level.getFluidState(block_pos).createLegacyBlock() : state;
                if (st.isAir() || st == target || (!destroy && !state.canSurvive(level, block_pos))) return false;
            }
            if (breaksExisting || (use && !has_water_potion)) {
                SelectedTool selected = selectTool(st, block_pos, true, breaksExisting);
                _can_destroy = applySelectedTool(selected);
                if (stop) return false;
                poweredMining = selected == null ? null : selected.charge();
                if (digger_item != null) {
                    _tool_would_break = poweredMining == null && tool_would_break(digger_item);
                } else {
                    if (use && !WandUtils.has_use_action(st) && !can_shear(st)) {
                        no_use_action = true;
                        return false;
                    }
                    no_tool = true;
                    needed_tool = (use || n_tools > 0) ? getNeededToolType(st) : "";
                    return false;
                }
                if (_tool_would_break) {
                    damaged_tool = true;
                    return false;
                }
            }
        } else {
            if (use) {
                if (digger_item == null && !has_water_potion) {
                    if (!WandUtils.has_use_action(st) && !can_shear(st)) {
                        no_use_action = true;
                        return false;
                    }
                    // Creative mode: synthesize the needed tool so useOn() works
                    digger_item = getCreativeUseTool(st);
                    if (digger_item == null) {
                        no_tool = true;
                        needed_tool = (use || n_tools > 0) ? getNeededToolType(st) : "";
                        return false;
                    }
                }
            }
        }
        if (xpCost > 0 && !canAffordXp(xpCost)) {
            Compat.displayClientMessage(player, Compat.translatable("wands.message.not_enough_xp")
                    .withStyle(ChatFormatting.RED), false);
            stop = true;
            return false;
        }
        if ((use) && (has_shear || creative) && state.is(Blocks.PUMPKIN)) {
            BlockSnapshot before = creative ? BlockSnapshot.capture(level, block_pos) : null;
            BlockState carved_pumpkin = Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, player.getDirection().getOpposite());
            if (!level.setBlockAndUpdate(block_pos, carved_pumpkin)) return false;
            recordUndo(block_pos, before);
            if (!creative) {
                ItemStack pumpkin_seeds = Items.PUMPKIN_SEEDS.getDefaultInstance();
                pumpkin_seeds.setCount(4);
                drop(block_pos, state, List.of(pumpkin_seeds));
                if (!_wand_would_break) {
                    hurt_main_hand(wand_stack);
                }
                consumeXp(xpCost);
            }
            return true;
        }

        if (canConvertToMud(st)) {
            BlockSnapshot before = creative ? BlockSnapshot.capture(level, block_pos) : null;
            BlockState mudState = Blocks.MUD.defaultBlockState();
            if (!level.setBlockAndUpdate(block_pos, mudState)) return false;
            recordUndo(block_pos, before);
            send_sound = Sounds.SPLASH.ordinal();
            if (!creative) {
                if (!_wand_would_break) {
                    hurt_main_hand(wand_stack);
                }
                consumeXp(xpCost);
            }
            return true;
        }

        p1_state = state;
        if (!destroy && !use && !(replace || needs_replace) && !state.canSurvive(level, block_pos)) {
            return false;
        }

        if (use && digger_item != null && (has_hoe || has_shovel || has_axe || has_shear || creative)) {
            BlockSnapshot before = creative ? BlockSnapshot.capture(level, block_pos) : null;
            BlockState originalState = level.getBlockState(block_pos);
            BlockHitResult hit_res = new BlockHitResult(new Vec3(block_pos.getX() + 0.5, block_pos.getY() + 1.0, block_pos.getZ() + 0.5), Direction.UP, block_pos, true);

            ItemStack tmp_item = player.getItemInHand(InteractionHand.OFF_HAND);
            player.setItemInHand(InteractionHand.OFF_HAND,digger_item);
            UseOnContext ctx = new UseOnContext(player, InteractionHand.OFF_HAND, hit_res);
            InteractionResult interaction_result = digger_item.useOn(ctx);
            player.setItemInHand(InteractionHand.OFF_HAND,tmp_item);
            if (interaction_result.consumesAction()) {
                recordUndo(block_pos, before);
                // Vanilla useOn() excludes the acting player from sounds/particles, so send them directly
                if (has_axe || (creative && WandUtils.can_axe_use(originalState))) {
                    if (HoneycombItem.WAX_OFF_BY_BLOCK.get().containsKey(originalState.getBlock())) {
                        ((ServerPlayer) player).connection.send(new ClientboundLevelEventPacket(3004, block_pos, 0, false));
                        send_sound = Sounds.AXE_WAX_OFF.ordinal();
                    } else if (WeatheringCopper.getPrevious(originalState).isPresent()) {
                        ((ServerPlayer) player).connection.send(new ClientboundLevelEventPacket(3005, block_pos, 0, false));
                        send_sound = Sounds.AXE_SCRAPE.ordinal();
                    } else {
                        send_sound = Sounds.AXE_STRIP.ordinal();
                    }
                }
                if (!creative) {
                    if (!_wand_would_break) {
                        hurt_main_hand(wand_stack);
                    }
                    consumeXp(xpCost);
                }
            } else {
                return false;
            }
            return true;
        }

        if (state == null) return false;
        if (creative) {
            BlockSnapshot before = BlockSnapshot.capture(level, block_pos);
            if (destroy) {
                if (before.state().isAir()) return false;
                state = level.getFluidState(block_pos).createLegacyBlock();
            } else {
                if (use) return false;
                if (!state.canSurvive(level, block_pos)) return false;
            }
            BlockPos doorPartner = doorPartnerForEdit(block_pos, before.state(), state);
            BlockSnapshot partnerBefore = doorPartner == null ? null : BlockSnapshot.capture(level, doorPartner);
            if (!before.changeState(level, block_pos, state)) return false;
            if (destroy) {
                player.awardStat(Stats.BLOCK_MINED.get(before.state().getBlock()));
                player.causeFoodExhaustion(0.005F);
            } else {
                state.getBlock().setPlacedBy(level, block_pos, state, player, state.getBlock().asItem().getDefaultInstance());
            }
            recordUndo(block_pos, before, doorPartner, partnerBefore);
            return true;
        }

        if (breaksExisting && !_can_destroy) return false;
        boolean dropLoot = breaksExisting && WandsMod.config.destroy_in_survival_drop;
        if (destroy) {
            placed = destroyBlock(block_pos, dropLoot);
        } else if (!use) {
            if (!state.canSurvive(level, block_pos)) return false;
            var withdrawals = externalCost > 0 ? inventory.reserveExternalMaterials(material, pa, externalCost)
                    : List.<InventoryManager.Withdrawal>of();
            if (withdrawals == null) return false;
            try {
                placed = breaksExisting ? changeMinedBlock(block_pos, state, dropLoot)
                        : level.setBlockAndUpdate(block_pos, state);
            } finally {
                if (!placed && !withdrawals.isEmpty()) inventory.returnExternalMaterials(material, pa, withdrawals);
            }
            if (placed) {
                if (pa != null) pa.placed += cost - externalCost;
                state.getBlock().setPlacedBy(level, block_pos, state, player, state.getBlock().asItem().getDefaultInstance());
            }
        }
        if (placed) {
            if (breaksExisting && digger_item != null && !_tool_would_break) {
                if (poweredMining != null) {
                    poweredMining.run();
                } else {
                    hurt_tool(digger_item, digger_item_slot);
                }
            }
            if (!this.unbreakable && !_wand_would_break) hurt_main_hand(wand_stack);
            consumeXp(xpCost);
        }
        return placed;
    }

    public boolean destroyBlock(BlockPos blockPos, boolean dropLoot) {
        return changeMinedBlock(blockPos, level.getFluidState(blockPos).createLegacyBlock(), dropLoot);
    }

    // Roll loot against the original state, then deliver it only after the single world write succeeds.
    private boolean changeMinedBlock(BlockPos blockPos, BlockState target, boolean dropLoot) {
        BlockState blockState = level.getBlockState(blockPos);
        if (blockState.isAir() || blockState == target) return false;

        BlockEntity blockEntity = dropLoot ? level.getBlockEntity(blockPos) : null;
        List<ItemStack> drops = List.of();
        if (dropLoot && mine_to_inventory) {
            drops = Block.getDrops(blockState, (ServerLevel) level, blockPos, blockEntity, player, digger_item);
            if (!inventory.canCollectDrops(this, player.getOffhandItem(), drops)) {
                if (!preview) Compat.displayClientMessage(player, Compat.translatable("wands.message.inventory_full").withStyle(ChatFormatting.RED), false);
                return false;
            }
        }
        if (!level.setBlock(blockPos, target, 3, 512)) return false;

        if (dropLoot && !mine_to_inventory) {
            // playerDestroy awards the mining stat and exhaustion along with the drops.
            //?if < 26.3 {
            blockState.getBlock().playerDestroy(level, player, blockPos, blockState, blockEntity, digger_item);
            //?} else {
            /*if (level instanceof ServerLevel slevel && player instanceof ServerPlayer splayer) {
                blockState.getBlock().playerDestroy(slevel, splayer, blockPos, blockState, blockEntity, digger_item);
            }
            *///?}
        } else {
            if (dropLoot) drop(blockPos, blockState, drops);
            player.awardStat(Stats.BLOCK_MINED.get(blockState.getBlock()));
            player.causeFoodExhaustion(0.005F);
        }
        return true;
    }

    private void drop(BlockPos blockPos, BlockState blockState, List<ItemStack> drops) {
        BlockPos drop_pos = drop_on_player ? player.getOnPos().above() : blockPos;
        for (ItemStack stack : drops) {
            if (!inventory.place_into(this, stack)) Block.popResource(level, drop_pos, stack);
        }

        if (!this.stop && digger_item != null && blockState.getBlock() instanceof DropExperienceBlock && !Compat.has_silktouch(digger_item, level)) {
            DropExperienceBlock dblock = (DropExperienceBlock) blockState.getBlock();
            int xp = ((DropExperienceBlockAccessor) dblock).getXpRange().sample(level.getRandom());
            //WandsMod.LOGGER.info("drop xp "+xp);
            if (xp > 0) {
                //?if  >= 1.21.11 {
                if (((ServerLevel) level).getGameRules().get(GameRules.BLOCK_DROPS))
                //?}else{
                /*if (level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS))
                *///?}
                {
                    ExperienceOrb.award((ServerLevel) level, Vec3.atCenterOf(drop_pos), xp);
                }
            }
        }
        if (stop) {
            if (!preview) {
                Compat.displayClientMessage(player,Compat.translatable("wands.message.inventory_full").withStyle(ChatFormatting.RED), false);
            }
        }
    }


    public boolean add_to_buffer(int x, int y, int z) {
        return add_to_buffer(x, y, z, null);
    }

    public boolean add_to_buffer(int x, int y, int z, BlockState with_state) {
        if (level.isOutsideBuildHeight(y)) {
            return false;
        }
        if (block_buffer.get_length() < limit) {
            if (!WandUtils.isChunkLoaded(level, x, z)) {
                return false;
            }
            BlockState st = level.getBlockState(tmp_pos.set(x, y, z));
            if (destroy || replace || use) {
                if (!st.isAir() || mode == Mode.AREA) {
                    if(use){
                        // Area mode adds offset positions (above surface), so check the actual target block
                        BlockState useTarget = st;
                        if (mode == Mode.AREA) {
                            tmp_pos.set(x, y, z).move(side, -1);
                            if (!WandUtils.isChunkLoaded(level, tmp_pos)) {
                                return false;
                            }
                            useTarget = level.getBlockState(tmp_pos);
                        }
                        if (canConvertToMud(useTarget) || can_destroy_or_use(useTarget, false) ||
                           (creative && (WandUtils.has_use_action(useTarget) || can_shear(useTarget)))) {
                            return block_buffer.add(x, y, z, this, with_state);
                        // Set warning flags when block can't be used (mirrors place_block logic)
                        } else if (!WandUtils.has_use_action(useTarget) && !can_shear(useTarget)) {
                            no_use_action = true;
                        } else {
                            no_tool = true;
                            needed_tool = (use || n_tools > 0) ? getNeededToolType(useTarget) : "";
                        }
                    }else {
                        return block_buffer.add(x, y, z, this, with_state);
                    }
                }
            } else {
                if (can_place(st, tmp_pos)) {
                   return block_buffer.add(x, y, z, this, with_state);
                }
            }
        } else {
            limit_reached = true;
        }
        return false;
    }

    private double xpInCurrentLevel() {
        int width = player.getXpNeededForNextLevel();
        double points = (double) player.experienceProgress * width;
        // An integral XP award can be stored just above or below the integer in vanilla's float bar.
        double nearest = Math.rint(points);
        return Math.abs(points - nearest) <= Math.ulp(player.experienceProgress) * width ? nearest : points;
    }

    private boolean canAffordXp(double cost) {
        double balance = WandUtils.xpAtLevel(player.experienceLevel) + xpInCurrentLevel();
        return balance + Math.ulp(player.experienceProgress) * player.getXpNeededForNextLevel() >= cost;
    }

    private void consumeXp(double cost) {
        if (cost == 0) return;
        double points = xpInCurrentLevel();
        double remaining = points - cost;
        double nearest = Math.rint(remaining);
        double precision = Math.ulp(player.experienceProgress) * player.getXpNeededForNextLevel();
        if (Math.abs(remaining - nearest) <= precision) remaining = nearest;
        double wholePointsSpent = Math.floor(points) - Math.floor(remaining);
        if (remaining < 0) {
            double total = Math.max(0, WandUtils.xpAtLevel(player.experienceLevel) + remaining);
            int low = 0;
            int high = player.experienceLevel;
            while (low + 1 < high) {
                int mid = low + (high - low) / 2;
                if (WandUtils.xpAtLevel(mid) <= total) low = mid;
                else high = mid;
            }
            player.experienceLevel = low;
            remaining = total - WandUtils.xpAtLevel(low);
        }
        player.experienceProgress = Math.min((float) (remaining / player.getXpNeededForNextLevel()), Math.nextDown(1.0f));
        player.totalExperience = (int) Math.max(0, player.totalExperience - wholePointsSpent);
    }

    public void update_tools() {
        digger_item_slot = -1;
        n_tools = 0;
        has_pickaxe = false;
        has_hoe = false;
        has_shovel = false;
        has_axe = false;
        has_shear = false;

        if (this.player_data == null) {
            return;
        }
        //?if  >= 1.21.2 {
        Optional<int[]> a = this.player_data.getIntArray("Tools");
        if (a.isEmpty()) {
            return;
        }
        int[] tools_slots = a.get();

        //?}else{
        /*int[] tools_slots = this.player_data.getIntArray("Tools");
        *///?}
        for (int t = 0; t < tools.length; t++) {
            tools[t].empty = true;
            tools[t].tool = null;
        }
        for (int t = 0; t < tools_slots.length; t++) {
            int slot = tools_slots[t];
            tools[slot].empty = true;
            ItemStack tool_item = player.getInventory().getItem(slot);
            tools[slot].tool = tool_item;
            if (tool_item.isEmpty()) continue;
            tools[slot].empty = false;
            Item item = tool_item.getItem();
            if (tool_item.is(ItemTags.PICKAXES) || WandsConfig.extra_pickaxes_list.contains(item)) {
                has_pickaxe = true;
                tools[slot].tooltype = ToolType.PICKAXE;
            }
            if (tool_item.is(ItemTags.HOES) || WandsConfig.extra_hoes_list.contains(item)) {
                has_hoe = true;
                tools[slot].tooltype = ToolType.HOE;
            }
            if (tool_item.is(ItemTags.SHOVELS) || WandsConfig.extra_shovels_list.contains(item)) {
                has_shovel = true;
                tools[slot].tooltype = ToolType.SHOVEL;
            }
            if (tool_item.is(ItemTags.AXES) || WandsConfig.extra_axes_list.contains(item)) {
                has_axe = true;
                tools[slot].tooltype = ToolType.AXE;
            }
            if (item instanceof ShearsItem || WandsConfig.extra_shears_list.contains(item)) {
                has_shear = true;
                tools[slot].tooltype = ToolType.SHEAR;
            }
            n_tools++;
        }
    }

    private record SelectedTool(ItemStack stack, int slot, Runnable charge) {}

    public boolean can_destroy_or_use(BlockState state, boolean check_speed) {
        return applySelectedTool(selectTool(state, pos, check_speed, false));
    }

    private boolean applySelectedTool(SelectedTool selected) {
        digger_item = selected == null ? null : selected.stack();
        if (selected == null) return false;
        digger_item_slot = selected.slot();
        return true;
    }

    private SelectedTool selectTool(BlockState state, BlockPos blockPos, boolean checkSpeed, boolean stopOnLowEnergy) {
        ItemStack underchargedTool = ItemStack.EMPTY;
        boolean needsReplace = replace_mode == 2 && !state.isAir() && !replace_fluid(state);
        boolean mining = destroy || replace || needsReplace;
        for (int i = 0; i < tools.length; i++) {
            var slot = tools[i];
            if (slot == null || slot.empty) continue;
            if (mining && !use) {
                var check = PoweredMining.prepare(slot.tool, level, blockPos, state, player);
                switch (check.status()) {
                    case READY -> { return new SelectedTool(slot.tool, i, check.charge()); }
                    case INSUFFICIENT_ENERGY -> {
                        if (underchargedTool.isEmpty()) underchargedTool = slot.tool;
                        continue;
                    }
                    case INELIGIBLE -> { continue; }
                    case UNRECOGNIZED -> { }
                }
            }
            if (tool_would_break(slot.tool)) continue;
            if ((mining && can_dig(state, checkSpeed, slot.tool)) ||
                (use && ((slot.tooltype == ToolType.HOE && WandUtils.is_tillable(state)) ||
                         (slot.tooltype == ToolType.AXE && WandUtils.can_axe_use(state)) ||
                         (slot.tooltype == ToolType.SHOVEL && WandUtils.is_flattenable(state)) ||
                         (slot.tooltype == ToolType.SHEAR && can_shear(state))))) {
                return new SelectedTool(slot.tool, i, null);
            }
        }
        if (stopOnLowEnergy && !underchargedTool.isEmpty()) {
            Compat.displayClientMessage(player, Compat.translatable("wands.message.tool_low_energy", underchargedTool.getHoverName())
                    .withStyle(ChatFormatting.RED), false);
            stop = true;
        }
        return null;
    }

    boolean can_dig(BlockState state, boolean check_speed, ItemStack digger) {
        if (digger == null) {
            return false;
        }
        //?if >=1.21 {
        boolean is_glass = state.getBlock() instanceof TransparentBlock;
        //?}else{
        /*boolean is_glass = state.getBlock() instanceof GlassBlock;
        *///?}
        boolean is_snow_layer = false;
        boolean can_shear = false;
        Block blk = state.getBlock();
        if (blk instanceof SnowLayerBlock) {
            is_snow_layer = state.getValue(SnowLayerBlock.LAYERS) == 1;
        }
        Item item_digger = digger.getItem();
        //?if >=1.20.5 {
            boolean is_tool = digger.get(DataComponents.TOOL)  != null ;
        //?}else{
          /*boolean is_tool=item_digger instanceof DiggerItem ;
        *///?}
        if ( !digger.isEmpty() && (is_tool || item_digger instanceof ShearsItem)) {
            boolean is_allowed = false;
            boolean minable = false;
            if (item_digger instanceof ShearsItem) {
                can_shear = can_shear(state);
                is_allowed = WandsConfig.shears_allowed.contains(blk);
            } else {
                //?if < 26.3 {
                if (item_digger instanceof AxeItem) {
                    is_allowed = WandsConfig.axe_allowed.contains(blk);
                } else {
                    if (item_digger instanceof ShovelItem) {
                        is_allowed = WandsConfig.shovel_allowed.contains(blk);
                    } else {
                        if (item_digger instanceof HoeItem) {
                            is_allowed = WandsConfig.hoe_allowed.contains(blk);
                        }else{
                            //TODO: find a new way to check if it's a pickaxe
                            is_allowed = WandsConfig.pickaxe_allowed.contains(blk);
                        }
                    }
                }
                //?} else {
                /*if (digger.is(ItemTags.AXES)) {
                    is_allowed = WandsConfig.axe_allowed.contains(blk);
                } else if (digger.is(ItemTags.SHOVELS)) {
                    is_allowed = WandsConfig.shovel_allowed.contains(blk);
                } else if (digger.is(ItemTags.HOES)) {
                    is_allowed = WandsConfig.hoe_allowed.contains(blk);
                } else {
                    is_allowed = WandsConfig.pickaxe_allowed.contains(blk);
                }
                *///?}
            }
            if (check_speed) {
                float destroy_speed = item_digger.getDestroySpeed(digger, state);
                boolean correct_tool = false;
                if (!digger.isEmpty()) {
                    //?if >=1.20.5 {
                    Tool dtool = digger.get(DataComponents.TOOL);
                    correct_tool = dtool != null && dtool.isCorrectForDrops(state);
                    //?}else{
                    /*correct_tool = item_digger.isCorrectToolForDrops(state);
                    *///?}
                }
                return creative || (destroy_speed > 1.0f && correct_tool)
                        || is_glass || is_snow_layer || is_allowed || can_shear;
            } else {
                return true;
            }
        }
        return false;
    }

    public boolean replace_fluid(BlockState state) {
        if (this.removes_water && this.removes_lava) {
            return state.getFluidState().is(FluidTags.WATER) || state.getFluidState().is(FluidTags.LAVA);
        } else if (this.removes_water) {
            return state.getFluidState().is(FluidTags.WATER);
        }
        return false;
    }

    public boolean can_place(BlockState state, BlockPos p) {
        if (replace_mode == 2) {
            // All: replace any block
            if (offhand_state != null && WandUtils.is_plant(offhand_state)) {
                return offhand_state.canSurvive(level, p);
            }
            return true;
        }
        if (replace_mode == 0) {
            // None: only air
            if (offhand_state != null && WandUtils.is_plant(offhand_state)) {
                return state.isAir() && offhand_state.canSurvive(level, p);
            }
            return state.isAir() ||
                    (has_empty_bucket && state.getFluidState().is(FluidTags.WATER)) ||
                    (has_empty_bucket && state.getFluidState().is(FluidTags.LAVA));
        }
        // Replaceable (default): air, fluids, plants, snow
        if (offhand_state != null && WandUtils.is_plant(offhand_state)) {
            return (state.isAir() || replace_fluid(state)) && offhand_state.canSurvive(level, p);
        } else {
            return (
                    state.isAir() || replace_fluid(state) || WandUtils.is_plant(state) ||
                            state.getBlock() instanceof SnowLayerBlock ||
                            (has_empty_bucket && state.getFluidState().is(FluidTags.WATER)) ||
                            (has_empty_bucket && state.getFluidState().is(FluidTags.LAVA))
            );
        }
    }

    public boolean can_shear(BlockState state) {
        return (
                state.is(BlockTags.LEAVES) ||
                        state.is(Blocks.COBWEB) ||
//?if >=1.21{
                        state.is(Blocks.SHORT_GRASS) ||
//?}
                        state.is(Blocks.FERN) ||
                        state.is(Blocks.DEAD_BUSH) ||
                        state.is(Blocks.VINE) ||
                        state.is(Blocks.TRIPWIRE) ||
                        state.is(Blocks.PUMPKIN) ||
                        state.is(BlockTags.WOOL) ||
                        state.is(Blocks.HANGING_ROOTS)
        );
    }

    boolean check_advancement(ServerAdvancementManager server_advancements, PlayerAdvancements player_advancements, String a) {

        RcId adv_id = RcId.tryParse(a);

        if (adv_id == null) {
            WandsMod.log("bad advancement: " + adv_id, prnt);
            return false;
        }
        //?if >=1.21 {
        AdvancementHolder adv = server_advancements.get(adv_id.id());
        //?}else{
        /*Advancement adv = server_advancements.getAdvancement(adv_id.id());
        *///?}
        if (adv == null) {
            WandsMod.log("bad advancement: " + adv_id, prnt);
            return false;
        }
        AdvancementProgress prog = player_advancements.getOrStartProgress(adv);
        return prog.isDone();
    }

    void check_advancements() {
        if (!creative && WandsMod.config.check_advancements && !level.isClientSide() && WandUtils.is_wand(wand_stack)) {
            PlayerAdvancements advs = ((ServerPlayer) player).getAdvancements();

            MinecraftServer server = player.level().getServer();
            if (server == null) return;
            ServerAdvancementManager advancements = server.getAdvancements();
            if (advancements == null) return;

            if (!Objects.equals(WandsMod.config.advancement_allow_stone_wand, "") && ((WandItem) (wand_stack.getItem())).tier == WandItem.WandTier.STONE_WAND) {
                if (!check_advancement(advancements, advs, WandsMod.config.advancement_allow_stone_wand)) {
                    return;
                }
            }
            if (!Objects.equals(WandsMod.config.advancement_allow_iron_wand, "") && ((WandItem) (wand_stack.getItem())).tier == WandItem.WandTier.IRON_WAND) {
                if (!check_advancement(advancements, advs, WandsMod.config.advancement_allow_iron_wand)) {
                    return;
                }
            }
            if (!Objects.equals(WandsMod.config.advancement_allow_diamond_wand, "") && ((WandItem) (wand_stack.getItem())).tier == WandItem.WandTier.DIAMOND_WAND) {
                if (!check_advancement(advancements, advs, WandsMod.config.advancement_allow_diamond_wand)) {
                    //WandsMod.log("need advancement: "+WandsMod.config.advancement_allow_diamond_wand,prnt);
                    return;
                }
            }
            if (!Objects.equals(WandsMod.config.advancement_allow_netherite_wand, "") && ((WandItem) (wand_stack.getItem())).tier == WandItem.WandTier.NETHERITE_WAND) {
                if (!check_advancement(advancements, advs, WandsMod.config.advancement_allow_netherite_wand)) {
                    return;
                }
            }
        }
    }

    public BlockPos get_pos_from_air(Vec3 hit) {
        if (player == null)
            return new BlockPos((int) hit.x, (int) hit.y, (int) hit.z);
        float r = player.getYRot();
        Vec3 eye = player.getEyePosition();
        Direction dir = player.getDirection();
        int offx = 0;
        int offy = 0;
        int offz = 0;
        switch (dir) {
            case NORTH:
            case SOUTH:
                if (hit.x < 0) {
                    offx = -1;
                }
                break;
            case EAST:
            case WEST:
                if (hit.z < 0) {
                    //offz = 1;
                    offz = -1;
                } else {

                }
                break;

        }
        if (hit.y < 0) {
            offy = -1;
        }

        //BlockPos p=new BlockPos((int) hit.x + offx, (int) hit.y + offy, (int) hit.z + offz).relative(dir,target_air_distance);
        return new BlockPos((int) hit.x + offx, (int) hit.y + offy, (int) hit.z + offz);
    }

    public void copy() {
        if (mode == Mode.COPY && modes != null && modes[mode.ordinal()] instanceof net.nicguzzo.wands.wand.modes.CopyMode copyMode) {
            copyMode.copyBlocks(this);
        }
    }

    private boolean tool_would_break(ItemStack tool) {
        if (tool == null) {
            return true;
        }
        int dmg = tool.getMaxDamage() - tool.getDamageValue();
        boolean would_break = dmg <= TOOL_DAMAGE_STOP;
        Item tool_item = tool.getItem();
        if (WandsMod.config.allow_wooden_tools_to_break) {
            if (Items.WOODEN_PICKAXE.getDefaultInstance().is(tool_item) ||
                    Items.WOODEN_AXE.getDefaultInstance().is(tool_item) ||
                    Items.WOODEN_SHOVEL.getDefaultInstance().is(tool_item) ||
                    Items.WOODEN_HOE.getDefaultInstance().is(tool_item)
            ) {
                return false;
            }
        }
        if (WandsMod.config.allow_stone_tools_to_break) {
            if (Items.STONE_PICKAXE.getDefaultInstance().is(tool_item) ||
                    Items.STONE_AXE.getDefaultInstance().is(tool_item) ||
                    Items.STONE_SHOVEL.getDefaultInstance().is(tool_item) ||
                    Items.STONE_HOE.getDefaultInstance().is(tool_item)
            ) {
                return false;
            }
        }
        //?if >=1.21.9 {
        if (WandsMod.config.allow_copper_tools_to_break) {
            if (Items.COPPER_PICKAXE.getDefaultInstance().is(tool_item) ||
                    Items.COPPER_AXE.getDefaultInstance().is(tool_item) ||
                    Items.COPPER_SHOVEL.getDefaultInstance().is(tool_item) ||
                    Items.COPPER_HOE.getDefaultInstance().is(tool_item)
            ) {
                return false;
            }
        }
        //?}
        if (WandsMod.config.allow_iron_tools_to_break) {
            if (Items.IRON_PICKAXE.getDefaultInstance().is(tool_item) ||
                    Items.IRON_AXE.getDefaultInstance().is(tool_item) ||
                    Items.IRON_SHOVEL.getDefaultInstance().is(tool_item) ||
                    Items.IRON_HOE.getDefaultInstance().is(tool_item)
            ) {
                return false;
            }
        }
        if (WandsMod.config.allow_diamond_tools_to_break) {
            if (Items.DIAMOND_PICKAXE.getDefaultInstance().is(tool_item) ||
                    Items.DIAMOND_AXE.getDefaultInstance().is(tool_item) ||
                    Items.DIAMOND_SHOVEL.getDefaultInstance().is(tool_item) ||
                    Items.DIAMOND_HOE.getDefaultInstance().is(tool_item)
            ) {
                return false;
            }
        }
        if (WandsMod.config.allow_netherite_tools_to_break) {
            if (Items.NETHERITE_PICKAXE.getDefaultInstance().is(tool_item) ||
                    Items.NETHERITE_AXE.getDefaultInstance().is(tool_item) ||
                    Items.NETHERITE_SHOVEL.getDefaultInstance().is(tool_item) ||
                    Items.NETHERITE_HOE.getDefaultInstance().is(tool_item)
            ) {
                return false;
            }
        }
        return would_break;
    }

    private boolean wand_would_break() {
        if (!WandUtils.is_wand(this.wand_stack)) {
            return true;
        }
        this.allow_wand_to_break = false;
        int dmg = this.wand_stack.getMaxDamage() - this.wand_stack.getDamageValue();
        WandItem wand_item = (WandItem) this.wand_stack.getItem();
        if (dmg <= 1) {
            switch (wand_item.tier) {
                case WOODEN_WAND:
                    this.allow_wand_to_break = WandsMod.config.allow_wooden_wand_to_break;
                    return !this.allow_wand_to_break;
                case STONE_WAND:
                    this.allow_wand_to_break = WandsMod.config.allow_stone_wand_to_break;
                    return !this.allow_wand_to_break;
                case COPPER_WAND:
                    this.allow_wand_to_break = WandsMod.config.allow_copper_wand_to_break;
                    return !this.allow_wand_to_break;
                case IRON_WAND:
                    this.allow_wand_to_break = WandsMod.config.allow_iron_wand_to_break;
                    return !this.allow_wand_to_break;
                case DIAMOND_WAND:
                    this.allow_wand_to_break = WandsMod.config.allow_diamond_wand_to_break;
                    return !this.allow_wand_to_break;
                case NETHERITE_WAND:
                    this.allow_wand_to_break = WandsMod.config.allow_netherite_wand_to_break;
                    return !this.allow_wand_to_break;
            }
        }
        if (wand_item.unbreakable) {
            return false;
        }
        return dmg <= 1;
    }

    private String getNeededToolType(BlockState state) {
        if (use) {
            return getNeededUseToolType(state);
        }
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            return "pickaxe";
        } else if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return "shovel";
        } else if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
            return "axe";
        } else if (state.is(BlockTags.MINEABLE_WITH_HOE)) {
            return "hoe";
        }
        return "";
    }
    private String getNeededUseToolType(BlockState state) {
        if (WandUtils.can_axe_use(state)) {
            return "axe";
        } else if (WandUtils.is_tillable(state)) {
            return "hoe";
        } else if (WandUtils.is_flattenable(state)) {
            return "shovel";
        }
        return "";
    }
    private ItemStack getCreativeUseTool(BlockState state) {
        if (WandUtils.can_axe_use(state)) {
            return Items.NETHERITE_AXE.getDefaultInstance();
        } else if (WandUtils.is_flattenable(state)) {
            return Items.NETHERITE_SHOVEL.getDefaultInstance();
        } else if (WandUtils.is_tillable(state)) {
            return Items.NETHERITE_HOE.getDefaultInstance();
        } else if (can_shear(state)) {
            return Items.SHEARS.getDefaultInstance();
        }
        return null;
    }
    /**
     * Check if any active block source (offhand or palette) contains a RotatedPillarBlock.
     * Used for determining whether to show axis-specific rotation options.
     * @return true if any pillar block is available for placement
     */
    public boolean hasPillarBlock() {
        // Check palette first
        if (palette.has_palette && !palette.palette_slots.isEmpty()) {
            for (Palette.PaletteSlot slot : palette.palette_slots) {
                if (slot.state != null && slot.state.getBlock() instanceof RotatedPillarBlock) {
                    return true;
                }
            }
        }
        // Check offhand
        if (offhand_state != null && offhand_state.getBlock() instanceof RotatedPillarBlock) {
            return true;
        }
        return false;
    }
}
