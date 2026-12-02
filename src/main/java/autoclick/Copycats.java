package autoclick;

import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class Copycats {
    private static final String BASE = "com.copycatsplus.copycats.foundation.copycat.";

    private static Class<?> multiBlock;
    private static Class<?> multiEntity;
    private static Class<?> singleEntity;
    private static Method vectorScale;
    private static Method vectorFromProperty;
    private static Method getStorage;
    private static Method allProperties;
    private static Method partHasCustom;
    private static Method singleHasCustom;

    static {
        try {
            multiBlock = Class.forName(BASE + "multistate.IMultiStateCopycatBlock");
            multiEntity = Class.forName(BASE + "multistate.IMultiStateCopycatBlockEntity");
            Class<?> storage = Class.forName(BASE + "multistate.MaterialItemStorage");
            vectorScale = multiBlock.getMethod("vectorScale", BlockState.class);
            vectorFromProperty = multiBlock.getMethod("getVectorFromProperty", BlockState.class, String.class);
            getStorage = multiEntity.getMethod("getMaterialItemStorage");
            allProperties = storage.getMethod("getAllProperties");
            partHasCustom = storage.getMethod("hasCustomMaterial", String.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            multiBlock = null;
            multiEntity = null;
        }
        try {
            singleEntity = Class.forName(BASE + "ICopycatBlockEntity");
            singleHasCustom = singleEntity.getMethod("hasCustomMaterial");
        } catch (ReflectiveOperationException | LinkageError e) {
            singleEntity = null;
        }
    }

    private Copycats() {}

    static boolean isMulti(BlockEntity be) {
        return multiEntity != null && multiEntity.isInstance(be);
    }

    static boolean isSingle(BlockEntity be) {
        return singleEntity != null && singleEntity.isInstance(be) && !isMulti(be);
    }

    static boolean hasCustom(BlockEntity be) {
        try {
            return (boolean) singleHasCustom.invoke(be);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return true;
        }
    }

    @SuppressWarnings("unchecked")
    static List<String> customParts(BlockEntity be) {
        List<String> parts = new ArrayList<>();
        if (!isMulti(be)) return parts;
        try {
            Object storage = getStorage.invoke(be);
            for (String part : (Set<String>) allProperties.invoke(storage)) {
                if ((boolean) partHasCustom.invoke(storage, part)) parts.add(part);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            parts.clear();
        }
        return parts;
    }

    static Vec3 partCenter(BlockState state, String part) {
        if (multiBlock == null || !multiBlock.isInstance(state.getBlock())) return null;
        try {
            Vec3i scale = (Vec3i) vectorScale.invoke(state.getBlock(), state);
            Vec3i index = (Vec3i) vectorFromProperty.invoke(state.getBlock(), state, part);
            return new Vec3(
                (index.getX() + 0.5) / scale.getX(),
                (index.getY() + 0.5) / scale.getY(),
                (index.getZ() + 0.5) / scale.getZ());
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
