package net.blueva.arcade.modules.bed_wars.support.special;

import net.blueva.arcade.api.config.ModuleConfigAPI;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ExplosionProtection {
    private final Set<String> protectedBlocks = new HashSet<>();

    public ExplosionProtection(ModuleConfigAPI config, String kind) {
        String path = "special_items." + kind + ".protected_blocks";
        List<String> defaults = kind.equals("fireball")
                ? List.of("OBSIDIAN", "CRYING_OBSIDIAN", "END_STONE", "GLASS")
                : List.of("OBSIDIAN", "CRYING_OBSIDIAN", "GLASS");
        List<String> configured = config.contains(path) ? config.getStringList(path) : defaults;
        if (configured != null) {
            for (String name : configured) {
                if (name != null && !name.isBlank()) protectedBlocks.add(normalize(name));
            }
        }
    }

    private static String normalize(String name) {
        String normalized = name.trim().toUpperCase(Locale.ROOT);
        return normalized.equals("ENDER_STONE") ? "END_STONE" : normalized;
    }

    public boolean protects(String material) {
        return protectedBlocks.contains(normalize(material));
    }

    public boolean shields(Location origin, Location target) {
        World world = origin.getWorld();
        if (protectedBlocks.isEmpty() || world == null || world != target.getWorld()) return false;
        int x = origin.getBlockX(), y = origin.getBlockY(), z = origin.getBlockZ();
        int tx = target.getBlockX(), ty = target.getBlockY(), tz = target.getBlockZ();
        double dx = tx + 0.5 - origin.getX(), dy = ty + 0.5 - origin.getY(), dz = tz + 0.5 - origin.getZ();
        int sx = Double.compare(dx, 0), sy = Double.compare(dy, 0), sz = Double.compare(dz, 0);
        if (dx < 0 && origin.getX() == x) x--;
        if (dy < 0 && origin.getY() == y) y--;
        if (dz < 0 && origin.getZ() == z) z--;
        double stepX = dx == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dx);
        double stepY = dy == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dy);
        double stepZ = dz == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dz);
        double nextX = dx == 0 ? Double.POSITIVE_INFINITY : ((sx > 0 ? x + 1 : x) - origin.getX()) / dx;
        double nextY = dy == 0 ? Double.POSITIVE_INFINITY : ((sy > 0 ? y + 1 : y) - origin.getY()) / dy;
        double nextZ = dz == 0 ? Double.POSITIVE_INFINITY : ((sz > 0 ? z + 1 : z) - origin.getZ()) / dz;
        // Visit every voxel crossed by the ray, excluding the target block itself.
        while (x != tx || y != ty || z != tz) {
            if (protects(world.getBlockAt(x, y, z).getType().name())) return true;
            double next = Math.min(nextX, Math.min(nextY, nextZ));
            if (nextX <= next + 1e-12) { x += sx; nextX += stepX; }
            if (nextY <= next + 1e-12) { y += sy; nextY += stepY; }
            if (nextZ <= next + 1e-12) { z += sz; nextZ += stepZ; }
        }
        return false;
    }
}
