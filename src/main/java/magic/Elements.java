package magic;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.CommandSource;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Locale;
import java.util.Set;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class Elements implements ModInitializer {
    public static final String[] IDS = {"fire", "water", "ice", "lightning", "earth", "air", "lava", "dark", "light", "nature"};
    public static final String[] NAMES = {"Огонь", "Вода", "Лёд", "Молния", "Земля", "Воздух", "Лава", "Тьма", "Свет", "Природа"};
    public static final String[] ICONS = {"✦", "≈", "❄", "ϟ", "◆", "〰", "♨", "◈", "☼", "❀"};
    public static final int[] COLORS = {0xFF7138, 0x43BFFF, 0xA8F4FF, 0xFFF06A, 0xB58A62, 0xD5F8FF, 0xFF4A22, 0xB56BFF, 0xFFF4B0, 0x67E58A};
    private static final String PREFIX = "magicelements:";
    private static final int MAX_MANA = 100;

    @Override
    public void onInitialize() {
        registerCommands();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (value(handler.player, "selected", -1) < 0) showMenu(handler.player);
            sendStatus(handler.player);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                int mana = Math.min(MAX_MANA, value(player, "mana", MAX_MANA) + (server.getTicks() % 10 == 0 ? 1 : 0));
                put(player, "mana", mana);
                int cooldown = Math.max(0, value(player, "cooldown", 0) - 1);
                put(player, "cooldown", cooldown);
                if (server.getTicks() % 10 == 0) sendStatus(player);
            }
        });
    }

    private static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            var root = literal("magic").executes(ctx -> { showMenu(ctx.getSource().getPlayerOrThrow()); return 1; });
            root.then(literal("menu").executes(ctx -> { showMenu(ctx.getSource().getPlayerOrThrow()); return 1; }));
            root.then(literal("status").executes(ctx -> { sendStatus(ctx.getSource().getPlayerOrThrow()); return 1; }));
            root.then(literal("cast").executes(ctx -> { cast(ctx.getSource().getPlayerOrThrow()); return 1; }));
            root.then(literal("upgrade").executes(ctx -> upgrade(ctx.getSource().getPlayerOrThrow())));
            root.then(literal("next").executes(ctx -> next(ctx.getSource().getPlayerOrThrow())));
            root.then(literal("select").then(argument("element", StringArgumentType.word())
                    .suggests((ctx, builder) -> CommandSource.suggestMatching(IDS, builder))
                    .executes(ctx -> select(ctx.getSource().getPlayerOrThrow(), StringArgumentType.getString(ctx, "element")))));
            dispatcher.register(root);
        });
    }

    private static int select(ServerPlayerEntity player, String id) {
        int index = index(id);
        if (index < 0) { player.sendMessage(Text.literal("§cНеизвестная стихия. Используй /magic"), false); return 0; }
        put(player, "selected", index);
        player.sendMessage(Text.literal("§d✧ §fВыбрана стихия: §e" + NAMES[index] + " §7(уровень " + level(player, index) + "/5)"), false);
        sendStatus(player);
        return 1;
    }

    private static int next(ServerPlayerEntity player) {
        int selected = value(player, "selected", -1);
        return select(player, IDS[(selected + 1 + IDS.length) % IDS.length]);
    }

    private static int upgrade(ServerPlayerEntity player) {
        int selected = value(player, "selected", -1);
        if (selected < 0) { showMenu(player); return 0; }
        int current = level(player, selected);
        if (current >= 5) { player.sendMessage(Text.literal("§6✦ Эта стихия уже достигла максимального уровня."), false); return 0; }
        int cost = current * 8;
        int xp = value(player, "xp", 0);
        if (xp < cost) {
            player.sendMessage(Text.literal("§cНужно " + cost + " очков магии. Сейчас: " + xp + ". Получай очки, разрушая блоки магией."), false);
            return 0;
        }
        put(player, "xp", xp - cost);
        put(player, "level_" + IDS[selected], current + 1);
        player.sendMessage(Text.literal("§d✧ §f" + NAMES[selected] + " улучшена до §eуровня " + (current + 1) + "§f! Форма заклинания стала мощнее."), false);
        sendStatus(player);
        return 1;
    }

    private static void showMenu(ServerPlayerEntity player) {
        player.sendMessage(Text.literal("§8§m--------------------------------"), false);
        player.sendMessage(Text.literal("§d§l       MAGIC ELEMENTS"), false);
        player.sendMessage(Text.literal("§7Выбери стихию командой §f/magic select <название>"), false);
        for (int i = 0; i < IDS.length; i++) {
            player.sendMessage(Text.literal("§e" + ICONS[i] + " §f" + NAMES[i] + " §7— уровень " + level(player, i) + "/5 §8(/magic select " + IDS[i] + ")"), false);
        }
        player.sendMessage(Text.literal("§8§m--------------------------------"), false);
        player.sendMessage(Text.literal("§b/magic cast §7— заклинание  §b/magic next §7— смена  §b/magic upgrade §7— улучшение"), false);
        sendStatus(player);
    }

    private static void sendStatus(ServerPlayerEntity player) {
        int selected = value(player, "selected", -1);
        String element = selected < 0 ? "Не выбрана" : NAMES[selected] + " " + level(player, selected) + "/5";
        int mana = value(player, "mana", MAX_MANA);
        int xp = value(player, "xp", 0);
        player.sendMessage(Text.literal("§d✧ §f" + element + "   §b✦ Мана " + mana + "/100   §a✧ Очки " + xp), true);
    }

    private static void cast(ServerPlayerEntity player) {
        int selected = value(player, "selected", -1);
        if (selected < 0) { showMenu(player); return; }
        int level = level(player, selected);
        int cost = 12 + level * 4;
        if (value(player, "cooldown", 0) > 0) { player.sendMessage(Text.literal("§cЗаклинание перезаряжается."), true); return; }
        if (value(player, "mana", MAX_MANA) < cost) { player.sendMessage(Text.literal("§bНедостаточно маны. Подожди её восстановления."), true); return; }

        ServerWorld world = player.getEntityWorld();
        Vec3d start = player.getEyePos();
        Vec3d end = start.add(player.getRotationVec(1.0F).multiply(14 + level * 3));
        var hit = world.raycast(new RaycastContext(start, end, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.ANY, player));
        Vec3d target = hit.getType() == HitResult.Type.MISS ? end : hit.getPos();
        put(player, "mana", value(player, "mana", MAX_MANA) - cost);
        put(player, "cooldown", Math.max(12, 34 - level * 4));

        ParticleEffect particle = particleFor(selected);
        for (int n = 1; n <= 24; n++) {
            Vec3d point = start.add(target.subtract(start).multiply(n / 24.0));
            world.spawnParticles(particle, point.x, point.y, point.z, 2, 0.07, 0.07, 0.07, 0.015);
        }
        world.spawnParticles(particle, target.x, target.y, target.z, 18 + level * 12, 0.35 + level * 0.08, 0.35 + level * 0.08, 0.35 + level * 0.08, 0.06);
        // Spell silhouette evolves with its level: compact halo -> orbit -> wide double ring.
        int ringPoints = 8 + level * 8;
        double ringRadius = 0.35 + level * 0.24;
        for (int n = 0; n < ringPoints; n++) {
            double angle = (Math.PI * 2.0 * n) / ringPoints;
            double wobble = Math.sin(angle * (1 + level)) * (0.05 * level);
            double px = target.x + Math.cos(angle) * (ringRadius + wobble);
            double pz = target.z + Math.sin(angle) * (ringRadius + wobble);
            double py = target.y + 0.15 + Math.sin(angle * 2.0) * (0.08 * level);
            world.spawnParticles(particle, px, py, pz, 1, 0.015, 0.015, 0.015, 0.01 + level * 0.006);
            if (level >= 4) world.spawnParticles(particle, target.x + Math.cos(angle) * ringRadius * 0.55, py + 0.18, target.z + Math.sin(angle) * ringRadius * 0.55, 1, 0.01, 0.01, 0.01, 0.01);
        }

        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos center = hit.getBlockPos();
            int radius = 1 + (level - 1) / 2;
            int broken = 0;
            for (BlockPos pos : BlockPos.iterateOutwards(center, radius, radius, radius)) {
                double dx = pos.getX() - center.getX();
                double dy = pos.getY() - center.getY();
                double dz = pos.getZ() - center.getZ();
                if (dx * dx + dy * dy + dz * dz > (radius + 0.35) * (radius + 0.35)) continue;
                BlockState state = world.getBlockState(pos);
                if (state.isAir() || state.getHardness(world, pos) < 0 || state.hasBlockEntity()) continue;
                if (state.isOf(Blocks.BEDROCK) || state.isOf(Blocks.BARRIER) || state.isOf(Blocks.END_PORTAL_FRAME)) continue;

                // Each element has a signature interaction, but every element can also break ordinary blocks.
                if (selected == 1 && (state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE))) {
                    world.setBlockState(pos, Blocks.AIR.getDefaultState());
                    continue;
                }
                if (selected == 2 && state.isOf(Blocks.WATER)) {
                    world.setBlockState(pos, Blocks.ICE.getDefaultState());
                    continue;
                }
                if (selected == 8 && state.isOf(Blocks.FIRE)) {
                    world.setBlockState(pos, Blocks.AIR.getDefaultState());
                    continue;
                }
                if (world.breakBlock(pos, true, player)) broken++;
                applyElementTerrain(world, pos, selected, level);
            }
            if (broken > 0) put(player, "xp", value(player, "xp", 0) + broken);
            player.sendMessage(Text.literal("§d✧ §fЗаклинание разрушило блоков: §e" + broken + " §7(получено очков: +" + broken + ")"), true);
        }
        player.getEntityWorld().playSound(null, player.getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, net.minecraft.sound.SoundCategory.PLAYERS, 0.8F, 0.7F + level * 0.12F);
        sendStatus(player);
    }

    private static void applyElementTerrain(ServerWorld world, BlockPos pos, int element, int level) {
        BlockPos above = pos.up();
        switch (element) {
            case 0 -> { // Fire
                if (world.getBlockState(above).isAir() && Math.random() < 0.22F + level * 0.08F)
                    world.setBlockState(above, Blocks.FIRE.getDefaultState());
            }
            case 1 -> { // Water: put out nearby fire
                for (BlockPos p : BlockPos.iterate(pos.add(-1, -1, -1), pos.add(1, 1, 1)))
                    if (world.getBlockState(p).isOf(Blocks.FIRE) || world.getBlockState(p).isOf(Blocks.SOUL_FIRE)) world.setBlockState(p, Blocks.AIR.getDefaultState());
            }
            case 2 -> { // Ice
                if (world.getBlockState(pos).isOf(Blocks.WATER)) world.setBlockState(pos, Blocks.ICE.getDefaultState());
                world.spawnParticles(ParticleTypes.SNOWFLAKE, pos.getX() + .5, pos.getY() + .7, pos.getZ() + .5, 3 * level, .25, .2, .25, .01);
            }
            case 3 -> world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 5 * level, .35, .35, .35, .08);
            case 4 -> world.spawnParticles(new net.minecraft.particle.BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.DIRT.getDefaultState()), pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 5 * level, .3, .3, .3, 0.05);
            case 5 -> world.spawnParticles(ParticleTypes.CLOUD, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 5 * level, .45, .35, .45, .03);
            case 6 -> { // Lava leaves glowing magma-like embers
                world.spawnParticles(ParticleTypes.LAVA, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 3 * level, .3, .3, .3, .02);
                if (world.getBlockState(above).isAir() && Math.random() < .12F * level) world.setBlockState(above, Blocks.FIRE.getDefaultState());
            }
            case 7 -> world.spawnParticles(ParticleTypes.SCULK_SOUL, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 5 * level, .3, .3, .3, .02);
            case 8 -> world.spawnParticles(ParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 4 * level, .25, .25, .25, .025);
            case 9 -> world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 4 * level, .3, .3, .3, .02);
        }
    }

    private static ParticleEffect particleFor(int element) {
        return switch (element) {
            case 0 -> ParticleTypes.FLAME;
            case 1 -> ParticleTypes.SPLASH;
            case 2 -> ParticleTypes.SNOWFLAKE;
            case 3 -> ParticleTypes.ELECTRIC_SPARK;
            case 4 -> ParticleTypes.CRIT;
            case 5 -> ParticleTypes.CLOUD;
            case 6 -> ParticleTypes.LAVA;
            case 7 -> ParticleTypes.SCULK_SOUL;
            case 8 -> ParticleTypes.END_ROD;
            default -> ParticleTypes.HAPPY_VILLAGER;
        };
    }

    private static int level(ServerPlayerEntity player, int element) {
        return Math.max(1, Math.min(5, value(player, "level_" + IDS[element], 1)));
    }

    private static int index(String id) {
        String value = id.toLowerCase(Locale.ROOT);
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(value)) return i;
        return -1;
    }

    private static int value(ServerPlayerEntity player, String key, int fallback) {
        String prefix = PREFIX + key + "=";
        for (String tag : player.getCommandTags()) {
            if (tag.startsWith(prefix)) {
                try { return Integer.parseInt(tag.substring(prefix.length())); }
                catch (NumberFormatException ignored) { return fallback; }
            }
        }
        return fallback;
    }

    private static void put(ServerPlayerEntity player, String key, int value) {
        String prefix = PREFIX + key + "=";
        Set<String> tags = player.getCommandTags();
        tags.removeIf(tag -> tag.startsWith(prefix));
        player.addCommandTag(prefix + value);
    }
}
