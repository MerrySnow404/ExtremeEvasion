package cc.sighs.extremeevasion.handler;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class KeySet<T> {
    private final ResourceKey<Registry<T>> registryKey;
    private final HashSet<ResourceKey<T>> resourceKeys = new HashSet<>();
    private final HashSet<TagKey<T>> tagKeys = new HashSet<>();
    private volatile Set<T> values = Set.of();
    private Registry<T> registry;

    public KeySet(ResourceKey<Registry<T>> registryKey) {
        this.registryKey = registryKey;
        MinecraftForge.EVENT_BUS.addListener(this::onTagsUpdated);
        MinecraftForge.EVENT_BUS.addListener(this::onServerAboutToStart);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
    }

    public synchronized void updateKeys(List<? extends String> keys) {
        resourceKeys.clear();
        tagKeys.clear();
        for (var key : keys) {
            if (key == null || key.isBlank()) continue;

            var isTag = key.charAt(0) == '#';
            var location = ResourceLocation.tryParse(isTag ? key.substring(1) : key);
            if (location == null) continue;

            if (isTag) {
                tagKeys.add(TagKey.create(registryKey, location));
                continue;
            }

            resourceKeys.add(ResourceKey.create(registryKey, location));
        }
        if (registry == null) return;

        updateValues(registry);
    }

    public synchronized void updateValues(Registry<T> registry) {
        this.registry = registry;
        var resolvedValues = new HashSet<T>();
        for (var resourceKey : resourceKeys) {
            var value = registry.get(resourceKey.location());
            resolvedValues.add(value);
        }
        for (var tagKey : tagKeys) {
            for (var value : registry.getTagOrEmpty(tagKey)) {
                resolvedValues.add(value.get());
            }
        }
        values = resolvedValues;
    }

    public boolean contains(T value) {
        return values.contains(value);
    }

    private void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            updateValues(event.getRegistryAccess().registryOrThrow(registryKey));
        }
    }

    private void onServerAboutToStart(ServerAboutToStartEvent event) {
        updateValues(event.getServer().registryAccess().registryOrThrow(registryKey));
    }

    private synchronized void onServerStopped(ServerStoppedEvent event) {
        registry = null;
        values = Set.of();
    }
}
