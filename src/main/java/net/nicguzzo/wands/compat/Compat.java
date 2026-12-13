package net.nicguzzo.wands.compat;

//?if<1.21.11{

 /*import com.mojang.blaze3d.systems.RenderSystem;
 import net.minecraft.client.gui.screens.Screen;
*///?}
//?if<=1.21.11{
/*import net.minecraft.client.resources.model.ModelBakery;
*///?}
//?if>26.1{
//?if fabric {
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
//?}
//?}
//?if >1.20.5{

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
    //?if>1.21.1{
        //?if<26.1{
        /*import net.minecraft.client.resources.model.AtlasManager;

        *///?}else{
        import net.minecraft.client.resources.model.sprite.AtlasManager;
        //?}
    import net.minecraft.client.renderer.texture.TextureAtlas;
    import net.minecraft.util.ProblemReporter;
    import net.minecraft.world.level.storage.TagValueInput;
    import net.minecraft.world.level.storage.TagValueOutput;
    //? if >=26.4 {
    /*import net.minecraft.client.gui.GuiPipeline;
    *///? } else {
    import net.minecraft.client.renderer.RenderPipelines;
    //? }
    //?}
//?}

import com.mojang.blaze3d.vertex.*;


import net.minecraft.client.Camera;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;


import net.nicguzzo.wands.menues.*;
import org.joml.Matrix4f;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.MutableComponent;
import net.nicguzzo.wands.utils.Colorf;

import java.util.*;

//?if forge {
/*import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.api.distmarker.Dist;
*///?}
//?if neoforge {

/*import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.api.distmarker.Dist;
*///?}

//?if fabric {
    //?if >26.1{

    //?}else{
    /*import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
    *///?}
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.api.EnvType;
//?}

public class Compat {

    private static RcId water_sprite=null;
    private static RcId lava_sprite=null;
    private static RcId atlasId=null;
    static public boolean has_mending(ItemStack item,Level l){
        //? if >= 1.21 {
            RegistryAccess ra=l.registryAccess();
            int level=0;
            try {
                level = ra.lookup(Registries.ENCHANTMENT).map(
                    e -> e.get(Enchantments.MENDING)).orElseThrow().map(
                    e -> EnchantmentHelper.getItemEnchantmentLevel(e, item)).orElseThrow();
            }catch( NoSuchElementException ignored){

            }
            return level>0;
        //? } else {

            /*return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MENDING,item)!=0;

        *///? }
     }

    static public int get_fortune_level(ItemStack item, Level l){
        //? if >= 1.21 {
            RegistryAccess ra=l.registryAccess();
            int level=0;
            try {
                level = ra.lookup(Registries.ENCHANTMENT).map(e -> e.get(Enchantments.FORTUNE)).orElseThrow().map(e -> EnchantmentHelper.getItemEnchantmentLevel(e, item)).orElseThrow();
            }catch( NoSuchElementException ignored){

            }
            return level;
        //? } else {

            /*return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE,item);

        *///? }
    }
    static public boolean has_silktouch(ItemStack item,Level l){
        //? if >= 1.21 {
            RegistryAccess ra=l.registryAccess();
            boolean st=false;
            try {
                st = 0 != ra.lookup(Registries.ENCHANTMENT).map(e -> e.get(Enchantments.SILK_TOUCH)).orElseThrow().map(e -> EnchantmentHelper.getItemEnchantmentLevel(e, item)).orElseThrow();
            }catch( NoSuchElementException ignored){

            }
            return st;
        //? } else {

            /*return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH,item)!=0;

        *///? }
    }

    static public boolean is_creative(Player player){
        //? if = 1.16.5 {
        /*
            return player.abilities.instabuild;
        */
        //? } else {
            return player.getAbilities().instabuild;
        //? }
    }
    static public Inventory get_inventory(Player player){
        //? if = 1.16.5 {
        /*
            return player.inventory;
        */
        //? } else {
            return player.getInventory();
        //? }
    }
    static public void set_color(float r, float g, float b, float a){
        //? if = 1.16.5 {
        /*
            RenderSystem.color4f(r,g,b,a);
        */
        //? } else {
            //? if < 1.21.11 {

            /*RenderSystem.setShaderColor(r,g,b,a);

            *///? }
        //? }
    }

    static public void open_menu(ServerPlayer player, ItemStack item, int m){

         //?if forge{
            /*SimpleMenuProvider provider = new SimpleMenuProvider(
                (containerId, playerInventory, serverPlayerInstance) -> {
                    switch(m){
                        case 0:
                            return new WandToolsMenu(containerId, playerInventory, item);
                        case 1:
                            return new PaletteMenu(containerId, playerInventory, item);
                        case 2:
                            return new MagicBagMenu(containerId, playerInventory, item);
                        case 3:
                            return new BlueprintMenu(containerId, playerInventory, item);
                    }
                    return null;
                },
                Component.literal("")
            );
            NetworkHooks.openScreen(player, provider, buf -> {
                buf.writeItemStack(item,false);
            });

        *///?}
        //?if neoforge {
            /*net.minecraft.world.SimpleMenuProvider provider = new net.minecraft.world.SimpleMenuProvider(
                (containerId, playerInventory, serverPlayerInstance) -> {
                    switch(m){
                        case 0: {
                            return new WandToolsMenu(containerId, playerInventory, item);
                        }
                        case 1: {
                            return new PaletteMenu(containerId, playerInventory, item);
                        }case 2: {
                            return new MagicBagMenu(containerId, playerInventory, item);
                        }case 3: {
                            return new BlueprintMenu(containerId, playerInventory, item);
                        }
                    }
                    return null;
                },
                net.minecraft.network.chat.Component.literal("")
            //? if >=26.4 {
            /^) {
                @Override
                public void writeClientSideData(ServerPlayer player, AbstractContainerMenu menu,
                                                net.minecraft.network.RegistryFriendlyByteBuf buffer) {
                    buffer.writeNbt(ItemStack_save(item, player.level()));
                }
            };
            player.openMenu(provider);
            ^///?} else {
            );
            player.openMenu(provider, buf -> buf.writeNbt(ItemStack_save(item, player.level())));
            //?}
        *///?}
        //?if fabric && < 1.21{
            /*ExtendedScreenHandlerFactory factory = new ExtendedScreenHandlerFactory() {
                @Override
                public Component getDisplayName() {
                    return Component.literal("");
                }
                @Override
                public void writeScreenOpeningData(ServerPlayer player, FriendlyByteBuf buf) {
                    buf.writeItem(item);
                }

                @Override
                public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {

                    switch(m){
                        case 0: {return new WandToolsMenu(containerId, playerInventory, item);
                        }
                        case 1: {
                            return new PaletteMenu(containerId, playerInventory, item);
                        }
                        case 2: {
                            return new MagicBagMenu(containerId, playerInventory, item);
                        }
                        case 3: {
                            return new BlueprintMenu(containerId, playerInventory, item);
                        }
                    }

                    return null;
                }
            };
            player.openMenu(factory);
        *///?}
        //?if fabric && >= 1.21 {
            switch(m) {
                case 0:
                    player.openMenu(new ExtendedMenuProvider<WandToolsMenuData>() {
                        @Override
                        public WandToolsMenuData getScreenOpeningData(ServerPlayer player) {
                            return new WandToolsMenuData(item);
                        }
                        @Override
                        public Component getDisplayName() {
                            return Component.literal("");
                        }
                        @Override
                        public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
                            return new WandToolsMenu(containerId, playerInventory, new WandToolsMenuData(item));
                        }
                    });
                    break;
                case 1:
                    player.openMenu(new ExtendedMenuProvider<PaletteMenuData>() {
                        @Override
                        public PaletteMenuData getScreenOpeningData(ServerPlayer player) {
                            return new PaletteMenuData(item);
                        }
                        @Override
                        public Component getDisplayName() {
                            return Component.literal("");
                        }
                        @Override
                        public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
                            return new PaletteMenu(containerId, playerInventory, new PaletteMenuData(item));
                        }
                    });
                    break;
                case 2:
                    player.openMenu(new ExtendedMenuProvider<MagicBagMenuData>() {
                        @Override
                        public MagicBagMenuData getScreenOpeningData(ServerPlayer player) {
                            return new MagicBagMenuData(item);
                        }
                        @Override
                        public Component getDisplayName() {
                            return Component.literal("");
                        }
                        @Override
                        public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
                            return new MagicBagMenu(containerId, playerInventory, new MagicBagMenuData(item));
                        }
                    });
                    break;
                case 3:
                    player.openMenu(new ExtendedMenuProvider<BlueprintMenuData>() {
                        @Override
                        public BlueprintMenuData getScreenOpeningData(ServerPlayer player) {
                            return new BlueprintMenuData(item);
                        }
                        @Override
                        public Component getDisplayName() {
                            return Component.literal("");
                        }
                        @Override
                        public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
                            return new BlueprintMenu(containerId, playerInventory, new BlueprintMenuData(item));
                        }
                    });
                    break;
            }
        //?}
    }

    /**
     * Normalizes a raw mouse button id to the legacy GLFW numbering
     * (0 = left, 1 = right, 2 = middle, 3/4 = side buttons).
     * Since 26.3 Minecraft uses SDL numbering (1 = left, 2 = middle, 3 = right, 4/5 = side).
     */
    static public int mouseButton(int raw){
        //? if >= 26.3 {
        /*return switch (raw) {
            case 1 -> 0;
            case 2 -> 2;
            case 3 -> 1;
            default -> raw >= 4 ? raw - 1 : raw;
        };
        *///?} else {
        return raw;
        //?}
    }

    static public void set_carried(Player player, AbstractContainerMenu menu, ItemStack itemStack){
            menu.setCarried(itemStack);
    }
    static public ItemStack get_carried(Player player,AbstractContainerMenu menu){
            return menu.getCarried();
    }
    static public void set_identity(PoseStack m){
            m.setIdentity();
    }
    static public MutableComponent translatable(String key){
        return Component.translatable(key);
    }
    static public MutableComponent translatable(String key, Object... args){
        return Component.translatable(key, args);
    }

    static public MutableComponent literal(String msg){
        return Component.literal(msg);
    }
    static public void register_key(KeyMapping k){
        //?if fabric {
            //?if >= 26.1 {
            net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(k);
            //?} else {
            /*net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(k);
            *///?}
        //?}
    }
    static public void render_info(){
            //ClientGuiEvent.RENDER_HUD.register((e,d)->{ WandsModClient.render_wand_info(e);});
    }

    static public BlockPos get_player_pos(Player player){
        return player.getOnPos();
    }
    //static public Vec3 get_player_pos_center(Player player) {
    //    return player.getOnPos().getCenter();
    //}
    static public boolean is_same(ItemStack i1,ItemStack i2){
        return ItemStack.isSameItem(i1,i2);
    }
    static public boolean is_same_with_components(ItemStack i1, ItemStack i2){
        //? if < 1.20.5 {

            /*return ItemStack.isSameItemSameTags(i1,i2);

        *///? } else {
            return ItemStack.isSameItemSameComponents(i1,i2);
        //? }
    }
    static public Level player_level(Player player){
        return player.level();
    }
    static public CompoundTag getTags(ItemStack stack){
        //? if < 1.20.5 {

            /*return stack.getOrCreateTag();

        *///? } else {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if(data!=null){
            return data.copyTag();
        }else{
            return new CompoundTag();
        }
        //? }
    }
    static public CompoundTag getExistingTags(ItemStack stack){
        //? if < 1.20.5 {

            /*return stack.getTag();

        *///? } else {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null ? data.copyTag() : null;
        //? }
    }
    static public void toast(Toast toast){
        //? if >= 26.2 {
        /*Minecraft.getInstance().gui.toastManager().addToast(toast);
        *///? } else if >= 1.21.6 {
        Minecraft.getInstance().getToastManager().addToast(toast);
        //? } else {
        /*Minecraft.getInstance().getToasts().addToast(toast);
        *///? }
    }
    static public CompoundTag ItemStack_save(ItemStack item, Level level){
        //? if >= 1.21.6 {
            HolderLookup.Provider provider=level.registryAccess();
            ProblemReporter.Collector reporter = new ProblemReporter.Collector();
            TagValueOutput tvo=TagValueOutput.createWithContext(reporter,provider);
            tvo.store(ItemStack.MAP_CODEC,item);
            return tvo.buildResult();
        //? } else {

            /*//? if >= 1.20.5 {
                return (CompoundTag) item.saveOptional(level.registryAccess());
            //? } else {

                /^return item.save(new CompoundTag());

            ^///? }

        *///? }
    }
    static public Optional<ItemStack> ItemStack_read(CompoundTag item,  Level level){
    //? if >= 1.21.6 {
        HolderLookup.Provider provider=level.registryAccess();
        ProblemReporter.Collector reporter = new ProblemReporter.Collector();
        TagValueInput tvi= (TagValueInput) TagValueInput.create(reporter,provider,item);
        return tvi.read(ItemStack.MAP_CODEC);
    //? } else {

        /*//? if >= 1.20.5 {
         return ItemStack.parse(level.registryAccess(), item);
        //? } else {

        /^return Optional.of(ItemStack.of(item));

        ^///? }

    *///? }
    }


    static public ItemStack readItemStackFromBuf(FriendlyByteBuf buf, Inventory playerInventory) {
        //? if < 1.20.5 {

        /*return buf.readItem();

        *///? } else {
            //? if < 1.21.11 {

            /*return ItemStack.parse(
                ((Level) playerInventory.player.level()).registryAccess(),
                buf.readNbt()
            ).orElse(ItemStack.EMPTY);

            *///? } else {
            return Objects.requireNonNull(buf.readNbt()).read(ItemStack.MAP_CODEC).orElse(ItemStack.EMPTY);
            //? }
        //? }
    }

    public static void playBlockSound(Level level, Player player, net.minecraft.core.BlockPos pos, BlockState state, boolean breaking) {
        //? if >=26.4 {
        /*var sounds = state.getSounds(level);
        (breaking ? sounds.breakSound() : sounds.placeSound()).ifPresent(sound ->
                level.playSound(player, pos, sound, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f));
        *///? } else {
        var sounds = state.getSoundType();
        level.playSound(player, pos, breaking ? sounds.getBreakSound() : sounds.getPlaceSound(),
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
        //? }
    }

    static public void blit(GuiGraphicsExtractor gui, RcId tx, int x, int y, float u, float v, int w, int h, int tex_w, int tex_h) {
        //? if < 1.20 {
        /*
            blit(poseStack, x, y, 0, 0, imageWidth, imageHeight);
        */
        //? } else {
            //? if >= 1.21.11 {
                //? if >=26.4 {
                /*gui.blit(GuiPipeline.TEXTURED, tx.id(), x, y, u, v, w, h, tex_w, tex_h);
                *///? } else {
                gui.blit(RenderPipelines.GUI_TEXTURED, tx.id(), x, y, u, v, w, h, tex_w, tex_h);
                //? }
            //? } else {

                /*//? if >= 1.21.2 {
                    gui.blit(RenderType::guiTextured, tx.res, x, y, u, v, w, h,tex_w, tex_h);
                //? } else {

                    /^gui.blit(tx.id(),x, y, u, v, w, h, tex_w, tex_h);

                ^///? }

            *///? }
        //? }
    }
    static public void renderComponentTooltip(GuiGraphicsExtractor gui, Font font, List<Component> lines, int mouseX, int mouseY) {
        //? if >= 1.21.11 {
        gui.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
        //? } else {

        /*gui.renderComponentTooltip(font, lines, mouseX, mouseY);

        *///? }
    }

    static public boolean hasShiftDown(){
        //? if >= 1.21.11 {
             return Minecraft.getInstance().hasShiftDown();
        //? } else {

            /*return Screen.hasShiftDown();

        *///? }
    }
    static public boolean hasControlDown(){
        //? if >= 1.21.11 {
             return Minecraft.getInstance().hasControlDown();
        //? } else {

        /*return Screen.hasControlDown();

        *///? }
    }
    static public boolean hasAltDown(){
        //? if >= 1.21.11 {
             return Minecraft.getInstance().hasAltDown();
        //? } else {

        /*return Screen.hasAltDown();

        *///? }
    }
    static public Optional<Boolean> getBoolean(CompoundTag tag,String key) {
        //? if >= 1.21.11 {
        return tag.getBoolean(key);
        //? } else {

             /*if(tag.contains(key)) {
                 return Optional.of(tag.getBoolean(key));
             }else{
                 return Optional.empty();
             }

        *///? }
    }
    static public Optional<Integer> getInt(CompoundTag tag, String key) {
        //? if >= 1.21.11 {
        return tag.getInt(key);
        //? } else {

        /*if(tag.contains(key)) {
            return Optional.of(tag.getInt(key));
        }else{
            return Optional.empty();
        }

        *///? }
    }
    static public Optional<CompoundTag> getCompound(CompoundTag tag, String key) {
        //? if >= 1.21.11 {
        return tag.getCompound(key);
        //? } else {

        /*if(tag.contains(key)) {
            return Optional.of(tag.getCompound(key));
        }else{
            return Optional.empty();
        }

        *///? }
    }
    static public Optional<ListTag> getList(CompoundTag tag, String key) {
        //? if >= 1.21.11 {
        return tag.getList(key);
        //? } else {

        /*if(tag.contains(key)) {
            return Optional.of(tag.getList(key,NbtType.COMPOUND));
        }else{
            return Optional.empty();
        }

        *///? }
    }
    static public Optional<String> getString(CompoundTag tag, String key) {
        //? if >= 1.21.11 {
        return tag.getString(key);
        //? } else {

        /*if(tag.contains(key)) {
            return Optional.of(tag.getString(key));
        }else{
            return Optional.empty();
        }

        *///? }
    }
    static public Optional<int[]> getIntArray(CompoundTag tag, String key) {
        //? if >= 1.21.11 {
        return tag.getIntArray(key);
        //? } else {

        /*if(tag.contains(key)) {
            return Optional.of(tag.getIntArray(key));
        }else{
            return Optional.empty();
        }

        *///? }
    }
    static public Optional<CompoundTag> getListCompound(ListTag list, int index) {
        //? if >= 1.21.11 {
        return list.getCompound(index);
        //? } else {

        /*if(index >= 0 && index < list.size()) {
            return Optional.of(list.getCompound(index));
        }else{
            return Optional.empty();
        }

        *///? }
    }
    static public Block getBlockById(String idStr) {
        if (idStr == null || idStr.isEmpty()) return Blocks.AIR;
        RcId rcid = RcId.tryParse(idStr);
        if (rcid == null || rcid.id() == null) return Blocks.AIR;
        //? if >= 1.21.11 {
        return BuiltInRegistries.BLOCK.get(rcid.id()).map(ref -> ref.value()).orElse(Blocks.AIR);
        //? } else {

        /*Block blk = BuiltInRegistries.BLOCK.get(rcid.id());
        return blk != null ? blk : Blocks.AIR;

        *///? }
    }
    static public String getBlockId(Block block) {
        if (block == null || block == Blocks.AIR) return "";
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }
    static public net.minecraft.world.item.Item getItemById(String idStr) {
        if (idStr == null || idStr.isEmpty()) return net.minecraft.world.item.Items.AIR;
        RcId rcid = RcId.tryParse(idStr);
        if (rcid == null || rcid.id() == null) return net.minecraft.world.item.Items.AIR;
        //? if >= 1.21.11 {
        return BuiltInRegistries.ITEM.get(rcid.id()).map(ref -> ref.value()).orElse(net.minecraft.world.item.Items.AIR);
        //? } else {
        /*net.minecraft.world.item.Item item = BuiltInRegistries.ITEM.get(rcid.id());
        return item != null ? item : net.minecraft.world.item.Items.AIR;
        *///? }
    }
    static public CompoundTag writeBlockState(BlockState state) {
        if (state == null) return new CompoundTag();
        return NbtUtils.writeBlockState(state);
    }
    static public BlockState readBlockState(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) return Blocks.AIR.defaultBlockState();
        // Blueprint palettes live in custom item data, so vanilla's 26.3 field rename
        // does not migrate them. Adapt a foreign palette entry without modifying the item.
        //? if >= 26.3 {
        /*tag = adaptBlockStateTag(tag, "Name", "Properties", "id", "properties");
        *///? } else {
        tag = adaptBlockStateTag(tag, "id", "properties", "Name", "Properties");
        //? }
        //? if >= 1.21.11 {
        return NbtUtils.readBlockState(BuiltInRegistries.BLOCK, tag);
        //? } else {
        /*return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag);
        *///? }
    }
    private static CompoundTag adaptBlockStateTag(CompoundTag tag, String fromId, String fromProperties,
                                                  String toId, String toProperties) {
        if (tag.contains(toId) || !tag.contains(fromId)) return tag;
        CompoundTag adapted = new CompoundTag();
        adapted.put(toId, tag.get(fromId));
        if (tag.contains(fromProperties)) adapted.put(toProperties, tag.get(fromProperties));
        return adapted;
    }
    static public long getWindow() {
        //? if >= 1.21.11 {
            return Minecraft.getInstance().getWindow().handle();
        //? } else {

            /*return Minecraft.getInstance().getWindow().getWindow();

        *///? }
    }
    static public float getPartialTick() {
        //? if >= 1.21.11 {
            return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        //? } else {

        /*//? if >= 1.21 {
            return 1.0f;
        //? } else {

            /^return Minecraft.getInstance().getFrameTime();

        ^///? }

        *///? }
    }
    static public int getKeyCode(KeyMapping km) {
        com.mojang.blaze3d.platform.InputConstants.Key key = ((net.nicguzzo.wands.mixin.KeyMappingAccessor) km).wands_getKey();
        if (key.getType() == com.mojang.blaze3d.platform.InputConstants.Type.MOUSE) {
            return -1;
        }
        return key.getValue();
    }
//? if >= 1.21.11 {
    static public KeyMapping newKeyMapping(String name,int key,KeyMapping.Category tab) {
        return new KeyMapping(name,key,tab);
    }
//? } else {

    /*static public KeyMapping newKeyMapping(String name,int key,String tab) {
        return new KeyMapping(name, key,tab);
    }

*///? }

    static public boolean isInsideBuildHeight(Level level, int y) {
//? if >= 1.21.11 {
        return level.isInsideBuildHeight(y);
//? } else {

        /*return !level.isOutsideBuildHeight(y);

*///? }
    }

    static public void saveCustomData(ItemStack stack,CompoundTag tag){
        //? if >= 1.20.5 {
            CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        //? }
    }
    static public boolean has_no_custom_data(ItemStack stack) {
        //? if >= 1.20.5 {
            return stack.get(DataComponents.CUSTOM_DATA) == null
                && stack.get(DataComponents.CUSTOM_NAME) == null;
        //? } else {

            /*return stack.getTag() == null;

        *///? }
    }
    static public List<ItemStack> get_shulker_contents(ItemStack shulker) {
        NonNullList<ItemStack> slots = NonNullList.withSize(27, ItemStack.EMPTY);
        //? if >= 1.21.1 {
        shulker.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(slots);
        //? } else {
        /*CompoundTag tag = shulker.getTagElement("BlockEntityTag");
        if (tag != null) {
            net.minecraft.world.ContainerHelper.loadAllItems(tag, slots);
        }
        *///? }
        return slots;
    }
    static public void set_shulker_contents(ItemStack shulker, List<ItemStack> items) {
        //? if >= 1.21.1 {
            shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        //? } else {

            /*CompoundTag shulker_tag = shulker.getOrCreateTagElement("BlockEntityTag");
            ListTag shulker_items = new ListTag();
            int slot = 0;
            for (ItemStack item : items) {
                if (!item.isEmpty()) {
                    CompoundTag stackTag = item.save(new CompoundTag());
                    stackTag.putByte("Slot", (byte) slot);
                    shulker_items.add(stackTag);
                }
                slot++;
            }
            shulker_tag.put("Items", shulker_items);

        *///? }
    }
    static public void consumerAddVertexColor(VertexConsumer consumer, Matrix4f matrix, float x,float y,float z,Colorf c) {
        //? if >= 1.21 {
        consumer.addVertex(matrix, x, y, z).setColor(c.r, c.g, c.b, c.a);
        //? } else {

        /*consumer.vertex(matrix, x, y, z).color(c.r, c.g, c.b, c.a).endVertex();

        *///? }
    }
    static public void consumerAddVertexColor(VertexConsumer consumer, float x,float y,float z,Colorf c) {
        //? if >= 1.21 {
        consumer.addVertex(x, y, z).setColor(c.r, c.g, c.b, c.a);
        //? } else {

        /*consumer.vertex(x, y, z).color(c.r, c.g, c.b, c.a).endVertex();

        *///? }
    }


    static public void consumerAddVertexUvColorNormalLight(VertexConsumer consumer, float x,float y,float z,float u,float v,int color,float nx,float ny, float nz,int light) {
        //? if >= 1.21 {
        consumer.addVertex(x, y, z).setUv(u, v).setColor(color).setNormal(nx,ny,nz).setLight(light);
        //? } else {

        /*consumer.vertex(x, y, z).uv(u,v).color(color).normal(nx,ny,nz).uv2(light).endVertex();

        *///? }
    }

    static public void consumerAddVertexUvColorNormalLight(VertexConsumer consumer, Matrix4f matrix, float x,float y,float z,float u,float v,int color,float nx,float ny, float nz,int light) {
        //? if >= 1.21 {
        consumer.addVertex(matrix, x, y, z).setUv(u, v).setColor(color).setNormal(nx,ny,nz).setLight(light);
        //? } else {

        /*consumer.vertex(matrix, x, y, z).color(color).uv(u,v).uv2(light).normal(nx,ny,nz).endVertex();

        *///? }
    }

    static public TextureAtlasSprite getFluidFlowSprite(boolean isWater) {
        //? if >= 1.21.11 {
        AtlasManager am = Minecraft.getInstance().getAtlasManager();
        if(atlasId==null)
            atlasId = RcId.parse("minecraft:blocks");
        TextureAtlas atlas = am.getAtlasOrThrow(atlasId.id());

            //? if >= 26.1 {
            if (isWater) {
                if(water_sprite==null)
                    water_sprite=RcId.withDefaultNamespace("block/water_flow");
                return atlas.getSprite(water_sprite.id());
            } else {
               if(lava_sprite==null)
                    lava_sprite=RcId.withDefaultNamespace("block/lava_flow");
                return atlas.getSprite(lava_sprite.id());
            }
            //? } else {
            /*if (isWater) {
                return atlas.getSprite(ModelBakery.WATER_FLOW.texture());
            } else {
                return atlas.getSprite(ModelBakery.LAVA_FLOW.texture());
            }
        *///?}
        //? } else {

        /*if (isWater) {
            return ModelBakery.WATER_FLOW.sprite();
        } else {
            return ModelBakery.LAVA_FLOW.sprite();
        }

        *///?}
    }
    static public Vec3 getCameraPosition(Camera camera){
        //? if >= 1.21.11 {
            return camera.position();
        //? } else {

            /*return camera.getPosition();

        *///? }
    }

    static public void displayClientMessage(Player player,Component component,boolean overlay){
        //? if >= 26.1 {
            if(overlay){
                player.sendOverlayMessage(component);
            }else{
                player.sendSystemMessage(component);
            }
        //? } else {

            /*player.displayClientMessage(component, overlay);

        *///? }
    }
    public enum Env{
        SERVER,
        CLIENT
    }
    public static Env getEnv() {
        //?if fabric{
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            return Env.CLIENT;
        }
        //?}

        //?if forge {
        /*if (FMLEnvironment.dist == Dist.CLIENT) {
            return Env.CLIENT;
        }
        *///?}

        //?if  neoforge && < 1.21.11{
        /*if (FMLEnvironment.dist == Dist.CLIENT) {
            return Env.CLIENT;
        }
        *///?}

        //?if neoforge && >= 1.21.11 {
        /*if (FMLEnvironment.getDist() == Dist.CLIENT) {
            return Env.CLIENT;
        }
        *///?}

        return Env.SERVER;
    }

    public final class NbtType {
        public static final int END = 0;
        public static final int BYTE = 1;
        public static final int SHORT = 2;
        public static final int INT = 3;
        public static final int LONG = 4;
        public static final int FLOAT = 5;
        public static final int DOUBLE = 6;
        public static final int BYTE_ARRAY = 7;
        public static final int STRING = 8;
        public static final int LIST = 9;
        public static final int COMPOUND = 10;
        public static final int INT_ARRAY = 11;
        public static final int LONG_ARRAY = 12;
        public static final int NUMBER = 99;
        private NbtType() {}
    }
    public static final int WHITE = -1;
    public static final int BLACK = -16777216;
    public static final int GRAY = -8355712;
    public static final int DARK_GRAY = -12566464;
    public static final int LIGHT_GRAY = -6250336;
    public static final int LIGHTER_GRAY = -4539718;
    public static final int RED = -65536;
    public static final int SOFT_RED = -2142128;
    public static final int GREEN = -16711936;
    public static final int BLUE = -16776961;
    public static final int YELLOW = -256;
    public static final int SOFT_YELLOW = -171;
    public static final int DARK_PURPLE = -11534256;
    public static final int HIGH_CONTRAST_DIAMOND = -11010079;
    public static final int COSMOS_PINK = -13108;
    public static final int TEXT_GRAY = -2039584;
    //?if < 26.3 {
    public static final int KEY_ESCAPE = org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
    public static final int KEY_ENTER = org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
    public static final int KEY_KP_ENTER = org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER;
    //?} else {
    /*public static final int KEY_ESCAPE = com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE;
    public static final int KEY_ENTER = com.mojang.blaze3d.platform.InputConstants.KEY_RETURN;
    public static final int KEY_KP_ENTER = com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER;
    *///?}

    public static boolean isKeyDown(long window, int keyCode) {
        //?if < 26.3 {
        return org.lwjgl.glfw.GLFW.glfwGetKey(window, keyCode) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        //?} else {
        /*java.nio.ByteBuffer state = org.lwjgl.sdl.SDLKeyboard.SDL_GetKeyboardState();
        return state != null && keyCode > 0 && keyCode < state.limit() && state.get(keyCode) != 0;
        *///?}
    }
}
