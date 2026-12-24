package com.alfgoto.rune.gameplay.altar;

import com.alfgoto.rune.text.Text;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * What is seen of an altar: black stone, crying obsidian, a dark red light beam, and an Interaction to right-click.
 * Only entities, never a block of the world, and none is saved: a crash leaves nothing.
 */
final class AltarModel {

    private static final NamespacedKey KEY = new NamespacedKey(Text.NAMESPACE, "cursed_altar");

    private AltarModel() {}

    static List<Entity> show(Location spot) {
        List<Entity> shown = new ArrayList<>();
        shown.add(block(spot, Material.POLISHED_BLACKSTONE, 0f, 1.4f, 0.3f));
        shown.add(block(spot, Material.CRYING_OBSIDIAN, 0.3f, 0.7f, 0.8f));
        shown.add(block(spot, Material.BLACKSTONE, 1.1f, 1.2f, 0.25f));
        BlockDisplay beam = block(spot, Material.RED_STAINED_GLASS, 1.35f, 0.2f, 48f);
        beam.setBrightness(new Display.Brightness(15, 15));
        beam.setViewRange(4f);
        beam.setGlowColorOverride(Color.fromRGB(0x8B0000));
        beam.setGlowing(true);
        shown.add(beam);
        shown.add(spot.getWorld().spawn(spot, Interaction.class, box -> {
            tag(box);
            box.setInteractionWidth(1.6f);
            box.setInteractionHeight(1.6f);
            box.setResponsive(true);
        }));
        return shown;
    }

    static boolean isAltar(Entity entity) {
        return entity.getPersistentDataContainer().has(KEY, PersistentDataType.BYTE);
    }

    private static BlockDisplay block(Location spot, Material material, float y, float width, float height) {
        return spot.getWorld().spawn(spot, BlockDisplay.class, display -> {
            tag(display);
            display.setBlock(material.createBlockData());
            display.setTransformation(new Transformation(
                    new Vector3f(-width / 2, y, -width / 2),
                    new AxisAngle4f(),
                    new Vector3f(width, height, width),
                    new AxisAngle4f()));
        });
    }

    private static void tag(Entity entity) {
        entity.setPersistent(false);
        entity.getPersistentDataContainer().set(KEY, PersistentDataType.BYTE, (byte) 1);
    }
}
