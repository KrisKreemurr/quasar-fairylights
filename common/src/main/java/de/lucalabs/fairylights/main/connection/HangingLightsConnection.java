package de.lucalabs.fairylights.main.connection;

import de.lucalabs.fairylights.main.util.StackData;
import de.lucalabs.fairylights.main.blocks.FairyLightBlocks;
import de.lucalabs.fairylights.main.fastener.Fastener;
import de.lucalabs.fairylights.main.feature.FeatureType;
import de.lucalabs.fairylights.main.feature.light.Light;
import de.lucalabs.fairylights.main.feature.light.LightBehavior;
import de.lucalabs.fairylights.main.items.HangingLightsConnectionItem;
import de.lucalabs.fairylights.main.items.LightVariant;
import de.lucalabs.fairylights.main.items.SimpleLightVariant;
import de.lucalabs.fairylights.main.sounds.FairyLightSounds;
import de.lucalabs.fairylights.main.string.StringType;
import de.lucalabs.fairylights.main.string.StringTypes;
import de.lucalabs.fairylights.main.util.ItemHelper;
import de.lucalabs.fairylights.main.items.DyeableItem;
import de.lucalabs.fairylights.main.util.Tags;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import de.lucalabs.fairylights.quasar.QuasiumLightColors;
import net.minecraft.world.phys.Vec3;

public final class HangingLightsConnection extends HangingFeatureConnection<Light<?>> {
    private static final int MAX_LIGHT = 15;
    private static final int STRING_LIGHT = 14;
    private static final int LIGHT_UPDATE_WAIT = 400;
    private static final int LIGHT_UPDATE_RATE = 10;

    private final Set<BlockPos> litBlocks = new HashSet<>();
    private final Set<BlockPos> oldLitBlocks = new HashSet<>();
    // Quasar: each lit block's light level (the strongest bulb in it) and, client side, its bulbs' colours
    private final Map<BlockPos, Integer> litLevels = new HashMap<>();
    private final Map<BlockPos, float[]> colorSums = new HashMap<>();
    private Map<BlockPos, Integer> publishedColors = new HashMap<>();

    private StringType string;
    private List<ItemStack> pattern;
    private boolean isOn = true;
    private int lightUpdateTime = (int) (Math.random() * LIGHT_UPDATE_WAIT / 2);

    private int lightUpdateIndex;

    public HangingLightsConnection(
            final ConnectionType<? extends HangingLightsConnection> type,
            final Level world,
            final Fastener<?> fastenerOrigin,
            final UUID uuid) {

        super(type, world, fastenerOrigin, uuid);
        this.string = StringTypes.BLACK_STRING;
        this.pattern = new ArrayList<>();
    }

    public StringType getString() {
        return this.string;
    }

    @Override
    public boolean interact(
            final Player player,
            final Vec3 hit,
            final FeatureType featureType,
            final int feature,
            final ItemStack heldStack,
            final InteractionHand hand) {

        if (featureType == FEATURE && DyeableItem.applyDye(this.pattern, feature, heldStack, player)) {
            this.computeCatenary();
            this.world.playSound(null, hit.x, hit.y, hit.z, FairyLightSounds.FEATURE_COLOR_CHANGE, SoundSource.BLOCKS, 1, 1);
            return true;
        }

        if (featureType == FEATURE && heldStack.is(Tags.LIGHTS)) {
            final int index = feature % this.pattern.size();
            final ItemStack light = this.pattern.get(index);
            if (!ItemStack.matches(light, heldStack)) {
                final ItemStack placed = heldStack.split(1);
                this.pattern.set(index, placed);
                ItemHelper.giveItemToPlayer(player, light);
                this.computeCatenary();
                this.world.playSound(
                        null,
                        hit.x,
                        hit.y,
                        hit.z,
                        FairyLightSounds.FEATURE_COLOR_CHANGE,
                        SoundSource.BLOCKS,
                        1,
                        1);
                return true;
            }
        }

        if (super.interact(player, hit, featureType, feature, heldStack, hand)) {
            return true;
        }

        this.isOn = !this.isOn;
        final SoundEvent lightSnd;
        final float pitch;

        if (this.isOn) {
            lightSnd = FairyLightSounds.FEATURE_LIGHT_TURNON;
            pitch = 0.6F;
        } else {
            lightSnd = FairyLightSounds.FEATURE_LIGHT_TURNOFF;
            pitch = 0.5F;
        }

        this.world.playSound(null, hit.x, hit.y, hit.z, lightSnd, SoundSource.BLOCKS, 1, pitch);
        this.computeCatenary();
        return true;
    }

    @Override
    public void onUpdate() {
        final boolean on = !this.isDynamic() && this.isOn;
        for (final Light<?> light : this.features) {
            light.tick(this.world, this.fastener.getConnectionPoint());
        }
        if (on && this.features.length > 0) {
            this.lightUpdateTime++;
            if (this.lightUpdateTime > LIGHT_UPDATE_WAIT && this.lightUpdateTime % LIGHT_UPDATE_RATE == 0) {
                if (this.lightUpdateIndex >= this.features.length) {
                    this.lightUpdateIndex = 0;
                    this.lightUpdateTime = this.world.getRandom().nextInt(LIGHT_UPDATE_WAIT / 2);
                } else {
                    final Light<?> light = this.features[this.lightUpdateIndex++];
                    final BlockPos pos = BlockPos.containing(light.getAbsolutePoint(this.fastener));
                    this.setLight(pos, this.litLevels.getOrDefault(pos, Math.max(STRING_LIGHT, light.getVariant().getLightLevel())));
                }
            }
        }
    }

    private void updateNeighbors(final Fastener<?> fastener) {
        this.world.updateNeighbourForOutputSignal(fastener.getPos(), FairyLightBlocks.FASTENER);
    }

    @Override
    protected Light<?>[] createFeatures(final int length) {
        return new Light<?>[length];
    }

    @Override
    protected boolean canReuse(final Light<?> feature, final int index) {
        return ItemStack.matches(feature.getItem(), this.getPatternStack(index));
    }

    @Override
    protected Light<?> createFeature(final int index, final Vec3 point, final float yaw, final float pitch) {
        final ItemStack lightData = this.getPatternStack(index);
        return this.createLight(index, point, yaw, pitch, lightData, LightVariant.get(lightData).orElse(SimpleLightVariant.FAIRY_LIGHT));
    }

    private ItemStack getPatternStack(final int index) {
        return this.pattern.isEmpty() ? ItemStack.EMPTY : this.pattern.get(index % this.pattern.size());
    }

    @Override
    protected void updateFeature(final Light<?> light) {
        super.updateFeature(light);
        if (!this.isDynamic() && this.isOn) {
            final BlockPos pos = BlockPos.containing(light.getAbsolutePoint(this.fastener));
            this.litBlocks.add(pos);
            // Quasar: string bulbs light at 14 (15 for the brightest kinds), a step under full so colours keep
            final int level = this.litLevels.merge(pos, Math.max(STRING_LIGHT, light.getVariant().getLightLevel()), Math::max);
            this.setLight(pos, level);
            if (this.world.isClientSide()) {
                final int rgb = QuasiumLightColors.colorOf(light);
                final float[] sum = this.colorSums.computeIfAbsent(pos, p -> new float[4]);
                sum[0] += (rgb >> 16 & 0xFF) / 255.0F;
                sum[1] += (rgb >> 8 & 0xFF) / 255.0F;
                sum[2] += (rgb & 0xFF) / 255.0F;
                sum[3]++;
            }
        }
    }

    private <T extends LightBehavior> Light<T> createLight(final int index, final Vec3 point, final float yaw, final float pitch, final ItemStack stack, final LightVariant<T> variant) {
        return new Light<>(index, point, yaw, pitch, stack, variant, 0.125F);
    }

    @Override
    protected float getFeatureSpacing() {
        if (this.pattern.isEmpty()) {
            return SimpleLightVariant.FAIRY_LIGHT.getSpacing();
        }
        float spacing = 0;
        for (final ItemStack patternLightData : this.pattern) {
            final float lightSpacing = LightVariant.get(patternLightData).orElse(SimpleLightVariant.FAIRY_LIGHT).getSpacing();
            if (lightSpacing > spacing) {
                spacing = lightSpacing;
            }
        }
        return spacing;
    }

    @Override
    protected void onBeforeUpdateFeatures() {
        this.oldLitBlocks.clear();
        this.oldLitBlocks.addAll(this.litBlocks);
        this.litBlocks.clear();
        this.litLevels.clear();
        this.colorSums.clear();
    }

    @Override
    protected void onAfterUpdateFeatures() {
        final boolean on = !this.isDynamic() && this.isOn;
        for (final Light<?> light : this.features) {
            light.power(on, this.isDynamic() || this.prevCatenary == null);
        }
        this.oldLitBlocks.removeAll(this.litBlocks);
        final Iterator<BlockPos> oldIter = this.oldLitBlocks.iterator();
        while (oldIter.hasNext()) {
            this.removeLight(oldIter.next());
            oldIter.remove();
        }
        if (this.world.isClientSide()) this.publishColors();
    }

    /** Quasar: each lit block's colour (its bulbs mixed) to Quasium's coloured light; gone blocks are cleared. */
    private void publishColors() {
        final Map<BlockPos, Integer> now = new HashMap<>();
        for (final Map.Entry<BlockPos, float[]> e : this.colorSums.entrySet()) {
            final float[] s = e.getValue();
            final float n = Math.max(1.0F, s[3]);
            now.put(e.getKey(), Math.round(s[0] / n * 255.0F) << 16 | Math.round(s[1] / n * 255.0F) << 8 | Math.round(s[2] / n * 255.0F));
        }
        for (final BlockPos pos : this.publishedColors.keySet()) {
            if (!now.containsKey(pos)) QuasiumLightColors.clear(this.world, pos);
        }
        for (final Map.Entry<BlockPos, Integer> e : now.entrySet()) {
            if (!e.getValue().equals(this.publishedColors.get(e.getKey()))) QuasiumLightColors.set(this.world, e.getKey(), e.getValue());
        }
        this.publishedColors = now;
    }

    @Override
    public void onRemove() {
        for (final BlockPos pos : this.litBlocks) {
            this.removeLight(pos);
        }
        if (this.world.isClientSide()) {
            for (final BlockPos pos : this.publishedColors.keySet()) QuasiumLightColors.clear(this.world, pos);
            this.publishedColors = new HashMap<>();
        }
    }

    private void removeLight(final BlockPos pos) {
        // Quasar: only the server places/removes the light blocks; a client doing it too guessed differently at
        // times, so the blocks flickered between both versions and the sections around kept rebuilding
        if (this.world.isClientSide()) return;
        if (this.world.getBlockState(pos).is(Blocks.LIGHT)) {
            this.world.removeBlock(pos, false);
        }
    }

    private void setLight(final BlockPos pos, final int level) {
        final int lv = Math.max(1, Math.min(MAX_LIGHT, level));
        if (this.world.isClientSide() || !this.world.isLoaded(pos)) return;
        final BlockState state = this.world.getBlockState(pos);
        if (state.is(Blocks.LIGHT)) {
            // ours (or an older string's level 15): match the bulb
            if (state.getValue(LightBlock.LEVEL) != lv) {
                this.world.setBlock(pos, state.setValue(LightBlock.LEVEL, lv), Block.UPDATE_CLIENTS);
            }
            return;
        }
        if (this.world.isEmptyBlock(pos) && this.world.getBrightness(LightLayer.BLOCK, pos) < lv) {
            this.world.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, lv), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag serialize() {
        final CompoundTag compound = super.serialize();
        compound.putBoolean("isOn", this.isOn);
        final ListTag litBlocks = new ListTag();
        for (final BlockPos litBlock : this.litBlocks) {
            final CompoundTag litBlockTag = new CompoundTag();
            litBlockTag.store("pos", BlockPos.CODEC, litBlock);
            litBlocks.add(litBlockTag);
        }
        compound.put("litBlocks", litBlocks);
        return compound;
    }

    @Override
    public void deserialize(final CompoundTag compound) {
        super.deserialize(compound);
        this.isOn = compound.getBooleanOr("isOn", false);
        this.litBlocks.clear();
        final ListTag litBlocks = compound.getListOrEmpty("litBlocks");
        for (int i = 0; i < litBlocks.size(); i++) {
            litBlocks.getCompoundOrEmpty(i).read("pos", BlockPos.CODEC).ifPresent(this.litBlocks::add);
        }
    }

    @Override
    public CompoundTag serializeLogic() {
        final CompoundTag compound = super.serializeLogic();
        HangingLightsConnectionItem.setString(compound, this.string);
        final ListTag tagList = new ListTag();
        for (final ItemStack light : this.pattern) {
            tagList.add(StackData.writeStack(light));
        }
        compound.put("pattern", tagList);
        return compound;
    }

    @Override
    public void deserializeLogic(final CompoundTag compound) {
        super.deserializeLogic(compound);
        this.string = HangingLightsConnectionItem.getString(compound);
        final ListTag patternList = compound.getListOrEmpty("pattern");
        this.pattern = new ArrayList<>();
        for (int i = 0; i < patternList.size(); i++) {
            this.pattern.add(StackData.readStack(patternList.get(i)));
        }
    }
}
