package com.mystipixel.royaltrade.config;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Persistent-data tags that mark an item as never tradeable, whatever its material. Another plugin's
 * menu items carry such a tag (RoyalJoin's hotbar items carry {@code royaljoin:item-id}) and hand out a
 * fresh copy when theirs goes missing, so a traded one would be a free extra. Entries are a full key
 * ({@code royaljoin:item-id}) or a whole namespace ({@code royaljoin:*}). Matched on the tag alone, so
 * no dependency on the plugin that set it is needed.
 */
public final class UntradeableKeys {

    /** Used when config.yml has no {@code untradeable-pdc-keys} list, so an old config is covered too. */
    public static final List<String> DEFAULTS = List.of("royaljoin:item-id");

    private final List<NamespacedKey> keys;
    private final Set<String> namespaces;

    private UntradeableKeys(List<NamespacedKey> keys, Set<String> namespaces) {
        this.keys = keys;
        this.namespaces = namespaces;
    }

    public static UntradeableKeys parse(List<String> entries, Logger logger) {
        List<NamespacedKey> keys = new ArrayList<>();
        Set<String> namespaces = new HashSet<>();
        for (String raw : entries) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String entry = raw.trim().toLowerCase(Locale.ROOT);
            if (entry.endsWith(":*") && entry.indexOf(':') == entry.length() - 2) {
                String namespace = entry.substring(0, entry.length() - 2);
                if (NamespacedKey.fromString(namespace + ":x") != null) {
                    namespaces.add(namespace);
                    continue;
                }
            } else if (entry.indexOf(':') > 0) {
                NamespacedKey key = NamespacedKey.fromString(entry);
                if (key != null) {
                    keys.add(key);
                    continue;
                }
            }
            logger.warning("untradeable-pdc-keys entry '" + raw.trim() + "' is not a namespace:key"
                    + " (or namespace:*); ignoring it.");
        }
        return new UntradeableKeys(List.copyOf(keys), Set.copyOf(namespaces));
    }

    public boolean isEmpty() {
        return keys.isEmpty() && namespaces.isEmpty();
    }

    /** Whether the stack itself carries one of the tags. */
    public boolean matches(ItemStack stack) {
        if (isEmpty() || stack == null || !stack.hasItemMeta()) {
            return false;
        }
        PersistentDataContainer container = stack.getItemMeta().getPersistentDataContainer();
        if (container == null) {
            return false;
        }
        for (NamespacedKey key : keys) {
            if (container.has(key)) {
                return true;
            }
        }
        if (!namespaces.isEmpty()) {
            for (NamespacedKey key : container.getKeys()) {
                if (namespaces.contains(key.getNamespace())) {
                    return true;
                }
            }
        }
        return false;
    }
}
