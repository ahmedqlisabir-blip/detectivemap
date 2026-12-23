package com.detectivemap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Random;

public class DistrictBuilder {
    private static ServerLevel L;
    private static BlockPos O;
    private static final Random RNG = new Random(4242);

    private static void set(int x, int y, int z, BlockState st) {
        L.setBlock(O.offset(x, y, z), st, 2);
    }
    private static void set(int x, int y, int z, Block b) { set(x, y, z, b.defaultBlockState()); }

    private static void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        fill(x1, y1, z1, x2, y2, z2, b.defaultBlockState());
    }
    private static void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState st) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++) set(x, y, z, st);
    }

    private static void placeMod(int x, int y, int z, String id, Direction facing, Block fallback) {
        Block b = ForgeRegistries.BLOCKS.getValue(ResourceLocation.tryParse(id));
        BlockState st = (b != null && b != Blocks.AIR) ? b.defaultBlockState() : fallback.defaultBlockState();
        if (st.hasProperty(HorizontalDirectionalBlock.FACING)) st = st.setValue(HorizontalDirectionalBlock.FACING, facing);
        set(x, y, z, st);
    }

    private static void door(int x, int y, int z, Block b, Direction f) {
        set(x, y, z, b.defaultBlockState().setValue(DoorBlock.FACING, f).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, y + 1, z, b.defaultBlockState().setValue(DoorBlock.FACING, f).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static void bed(int x, int y, int z, Direction f) {
        set(x, y, z, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, f).setValue(BedBlock.PART, BedPart.FOOT));
        BlockPos hp = O.offset(x, y, z).relative(f);
        L.setBlock(hp, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, f).setValue(BedBlock.PART, BedPart.HEAD), 2);
    }

    private static void lamp(int x, int z) {
        set(x, 0, z, Blocks.DARK_OAK_FENCE);
        set(x, 1, z, Blocks.IRON_BARS);
        set(x, 2, z, Blocks.IRON_BARS);
        set(x, 3, z, Blocks.DARK_OAK_FENCE);
        set(x, 4, z, Blocks.LANTERN.defaultBlockState());
    }

    private static void noteChest(int x, int y, int z, Direction f, String title, String... extraItems) {
        set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, f));
        if (L.getBlockEntity(O.offset(x, y, z)) instanceof ChestBlockEntity c) {
            ItemStack clue = new ItemStack(Items.PAPER);
            clue.setHoverName(Component.literal("§e[Улика] §f" + title));
            c.setItem(0, clue);
            int slot = 1;
            for (String id : extraItems) {
                Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(id));
                if (it != null && it != Items.AIR && slot < 27) c.setItem(slot++, new ItemStack(it, 1));
            }
        }
    }

    public static void build(ServerLevel sl, BlockPos origin, ServerPlayer sp) {
        L = sl; O = origin;
        // 1. Очистка площадки и мокрые булыжные улицы + гавань
        fill(0, 0, 0, 62, 16, 56, Blocks.AIR);
        fill(0, -4, 0, 62, -1, 56, Blocks.DEEPSLATE_BRICKS);
        for (int x = 0; x <= 62; x++) {
            for (int z = 0; z <= 41; z++) {
                int r = RNG.nextInt(10);
                Block gb = (z == 41 || x == 0 || x == 62) ? Blocks.DEEPSLATE_BRICKS
                        : r < 2 ? Blocks.DEEPSLATE_TILES
                        : r < 4 ? Blocks.CRACKED_DEEPSLATE_TILES
                        : r < 6 ? Blocks.MOSSY_COBBLESTONE
                        : r < 8 ? Blocks.COBBLESTONE : Blocks.ANDESITE;
                set(x, -1, z, gb);
            }
        }
        // Лужи на асфальте
        int[][] puddles = {{10,20},{11,20},{10,21},{29,15},{30,15},{35,28},{36,28},{14,34},{15,34},{48,26},{49,26}};
        for (int[] p : puddles) set(p[0], -1, p[1], Blocks.WATER);

        // Гавань и вода
        fill(1, -3, 42, 61, -1, 55, Blocks.WATER);
        fill(0, 0, 41, 62, 0, 41, Blocks.STONE_BRICK_SLAB); // парапет набережной
        for (int x = 4; x <= 60; x += 8) set(x, 0, 41, Blocks.DARK_OAK_FENCE);
        for (int x = 4; x <= 60; x += 12) lamp(x, 40);

        // 2. Гостиница-Бар «Последний Рейс» (2 этажа, dx 4..26, dz 4..18)
        buildHotel();

        // 3. Переулок-МЕСТО ПРЕСТУПЛЕНИЯ позади гостиницы (dx 4..26, dz 0..3)
        fill(3, 0, 0, 27, 5, 0, Blocks.BRICKS);
        fill(3, 5, 0, 27, 5, 0, Blocks.DEEPSLATE_BRICKS);
        fill(3, 0, 0, 3, 4, 4, Blocks.BRICKS);
        fill(26, 0, 1, 26, 2, 3, Blocks.IRON_BARS); // закрытая решётка в конце переулка
        set(10, -1, 2, Blocks.WATER); set(11, -1, 2, Blocks.WATER);
        set(15, 0, 2, Blocks.RED_CARPET); set(16, 0, 2, Blocks.RED_CARPET); set(15, 0, 1, Blocks.RED_CARPET);
        set(14, 3, 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(14, 4, 1, Blocks.CHAIN);
        set(20, 0, 1, Blocks.BARREL); set(21, 0, 1, Blocks.BARREL);
        noteChest(19, 0, 1, Direction.SOUTH, "Разорванный билет №14 на ночной паром", "minecraft:compass", "drunkenness:whiskey");

        // 4. Площадь «Фонарная» (dx 16..28, dz 22..32)
        fill(16, -1, 22, 28, -1, 32, Blocks.POLISHED_ANDESITE);
        fill(20, 0, 25, 24, 0, 29, Blocks.STONE_BRICKS);
        fill(21, 0, 26, 23, 0, 28, Blocks.WATER);
        set(22, 0, 27, Blocks.DEEPSLATE_BRICKS); set(22, 1, 27, Blocks.DEEPSLATE_BRICKS);
        set(22, 2, 27, Blocks.SOUL_LANTERN);
        lamp(16, 22); lamp(28, 22); lamp(16, 32); lamp(28, 32);
        placeMod(18, 0, 24, "realinteract:chair", Direction.SOUTH, Blocks.SPRUCE_STAIRS);
        placeMod(26, 0, 24, "realinteract:chair", Direction.SOUTH, Blocks.SPRUCE_STAIRS);

        // 5. Радио-будка диспетчера (dx 32..39, dz 19..25)
        fill(32, 0, 19, 39, 3, 25, Blocks.CYAN_TERRACOTTA);
        fill(33, 0, 20, 38, 2, 24, Blocks.AIR);
        fill(32, -1, 19, 39, -1, 25, Blocks.SPRUCE_PLANKS);
        fill(33, 1, 25, 37, 2, 25, Blocks.GLASS_PANE);
        fill(32, 1, 21, 32, 2, 23, Blocks.GLASS_PANE);
        fill(31, 4, 18, 40, 4, 26, Blocks.DEEPSLATE_BRICKS);
        door(35, 0, 19, Blocks.IRON_DOOR, Direction.SOUTH);
        // Радиомачта на крыше
        for (int y = 5; y <= 11; y++) set(35, y, 22, Blocks.IRON_BARS);
        set(35, 12, 22, Blocks.SOUL_LANTERN);
        placeMod(37, 0, 23, "realinteract:table", Direction.WEST, Blocks.CRAFTING_TABLE);
        placeMod(37, 0, 22, "realinteract:chair", Direction.SOUTH, Blocks.SPRUCE_STAIRS);
        placeMod(33, 0, 23, "realinteract:shelf", Direction.EAST, Blocks.BOOKSHELF);
        set(34, 2, 22, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(34, 3, 22, Blocks.CHAIN);
        noteChest(37, 0, 20, Direction.WEST, "Журнал дежурств: звонок в 02:17 из номера 202", "minecraft:spyglass");

        // 6. Рельсы и заброшенный трамвай (dz 35..38)
        for (int x = 2; x <= 60; x++) {
            set(x, -1, 36, Blocks.GRAVEL); set(x, -1, 37, Blocks.GRAVEL);
            set(x, 0, 36, Blocks.RAIL);
        }
        fill(36, 0, 35, 48, 3, 38, Blocks.OXIDIZED_COPPER);
        fill(37, 1, 36, 47, 2, 37, Blocks.AIR);
        fill(36, 0, 35, 48, 0, 38, Blocks.SPRUCE_PLANKS);
        for (int x = 38; x <= 46; x += 2) { set(x, 1, 35, Blocks.GLASS_PANE); set(x, 1, 38, Blocks.GLASS_PANE); }
        fill(36, 4, 35, 48, 4, 38, Blocks.TUFF);
        set(42, 0, 35, Blocks.AIR); set(42, 1, 35, Blocks.AIR); // вход в трамвай
        set(40, 2, 36, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(40, 3, 36, Blocks.CHAIN);
        noteChest(47, 1, 37, Direction.WEST, "Потёртая записная книжка кондуктора", "drunkenness:beer");

        // 7. Старый склад у гавани (dx 42..58, dz 4..18)
        fill(42, 0, 4, 58, 6, 18, Blocks.STONE_BRICKS);
        fill(43, 0, 5, 57, 5, 17, Blocks.AIR);
        fill(42, -1, 4, 58, -1, 18, Blocks.COBBLED_DEEPSLATE);
        fill(42, 7, 4, 58, 7, 18, Blocks.WEATHERED_COPPER);
        fill(48, 0, 18, 52, 3, 18, Blocks.AIR); // широкие ворота
        fill(46, 0, 7, 48, 1, 9, Blocks.BARREL);
        fill(53, 0, 6, 56, 2, 8, Blocks.SPRUCE_PLANKS);
        set(50, 5, 11, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(50, 6, 11, Blocks.CHAIN);
        noteChest(55, 0, 15, Direction.NORTH, "Накладная на ящики с абсентом", "drunkenness:absinthe", "drunkenness:wine");

        // 8. Деревянный пирс в гавани (dx 18..26, dz 42..54)
        fill(18, 0, 42, 26, 0, 54, Blocks.SPRUCE_PLANKS);
        for (int z = 44; z <= 54; z += 5) {
            fill(18, -3, z, 18, 0, z, Blocks.STRIPPED_SPRUCE_LOG);
            fill(26, -3, z, 26, 0, z, Blocks.STRIPPED_SPRUCE_LOG);
        }
        lamp(18, 54); lamp(26, 54);
        set(20, 1, 52, Blocks.BARREL); set(21, 1, 52, Blocks.BARREL);
        noteChest(22, 1, 53, Direction.NORTH, "Ключ от подвала и промокшая фотография", "drunkenness:herbal_liqueur", "minecraft:iron_ingot");

        // Атмосфера: осенний дождь и сумерки
        sl.setDayTime(12850L);
        sl.setWeatherParameters(0, 24000, true, false);

        // Координаты всех локаций прямо в чат!
        sp.sendSystemMessage(Component.literal("§6═════ §eПорт Крон построен! §6═════"));
        sp.sendSystemMessage(Component.literal("§7Гостиница (вход): §f" + O.offset(14, 0, 18).toShortString()));
        sp.sendSystemMessage(Component.literal("§7Номер 201 (ты): §f" + O.offset(9, 5, 11).toShortString()));
        sp.sendSystemMessage(Component.literal("§7Номер 202 (жертва): §f" + O.offset(18, 5, 11).toShortString()));
        sp.sendSystemMessage(Component.literal("§cМесто преступления: §f" + O.offset(15, 0, 2).toShortString()));
        sp.sendSystemMessage(Component.literal("§7Площадь «Фонарная»: §f" + O.offset(22, 0, 27).toShortString()));
        sp.sendSystemMessage(Component.literal("§7Радио-будка: §f" + O.offset(35, 0, 22).toShortString()));
        sp.sendSystemMessage(Component.literal("§7Трамвай: §f" + O.offset(42, 1, 36).toShortString()));
        sp.sendSystemMessage(Component.literal("§7Склад: §f" + O.offset(50, 0, 12).toShortString()));
        sp.sendSystemMessage(Component.literal("§7Пирс (тайник): §f" + O.offset(22, 1, 53).toShortString()));
    }

    private static void buildHotel() {
        // Стены из старого кирпича и тёмного дерева
        fill(4, 0, 4, 26, 9, 18, Blocks.BRICKS);
        fill(5, 0, 5, 25, 4, 17, Blocks.AIR);
        fill(5, 5, 5, 25, 8, 17, Blocks.AIR);
        fill(4, -1, 4, 26, -1, 18, Blocks.DARK_OAK_PLANKS);
        fill(4, 4, 4, 26, 4, 18, Blocks.SPRUCE_PLANKS); // пол 2 этажа
        fill(3, 10, 3, 27, 10, 19, Blocks.DEEPSLATE_BRICKS); // крыша
        fill(3, 11, 3, 27, 11, 3, Blocks.STONE_BRICKS);
        fill(3, 11, 19, 27, 11, 19, Blocks.STONE_BRICKS);

        // Окна с тёплым светом
        for (int x = 7; x <= 23; x += 4) {
            set(x, 1, 18, Blocks.GLASS_PANE); set(x, 2, 18, Blocks.GLASS_PANE);
            set(x, 6, 18, Blocks.GLASS_PANE); set(x, 7, 18, Blocks.GLASS_PANE);
            set(x, 6, 4, Blocks.GLASS_PANE);  set(x, 7, 4, Blocks.GLASS_PANE);
        }
        // Главный вход + чёрный ход в переулок преступления
        door(14, 0, 18, Blocks.DARK_OAK_DOOR, Direction.NORTH);
        door(15, 0, 18, Blocks.DARK_OAK_DOOR, Direction.NORTH);
        door(7, 0, 4, Blocks.SPRUCE_DOOR, Direction.SOUTH);

        // 1 этаж: бар, диваны, столы, стулья
        fill(6, 0, 7, 18, 0, 7, Blocks.DARK_OAK_PLANKS); // стойка бара
        placeMod(8, 0, 6, "realinteract:shelf", Direction.SOUTH, Blocks.BOOKSHELF);
        placeMod(12, 0, 6, "realinteract:shelf", Direction.SOUTH, Blocks.BOOKSHELF);
        placeMod(16, 0, 6, "realinteract:wardrobe", Direction.SOUTH, Blocks.BARREL);
        noteChest(6, 0, 6, Direction.SOUTH, "Долговая расписка бармена", "drunkenness:whiskey", "drunkenness:aperitivo", "drunkenness:beer");

        placeMod(8, 0, 12, "realinteract:table", Direction.NORTH, Blocks.CRAFTING_TABLE);
        placeMod(7, 0, 12, "realinteract:chair", Direction.EAST, Blocks.SPRUCE_STAIRS);
        placeMod(9, 0, 12, "realinteract:chair", Direction.WEST, Blocks.SPRUCE_STAIRS);
        placeMod(19, 0, 14, "realinteract:sofa", Direction.WEST, Blocks.RED_CARPET);
        placeMod(19, 0, 15, "realinteract:sofa", Direction.WEST, Blocks.RED_CARPET);
        fill(10, 0, 10, 18, 0, 15, Blocks.RED_CARPET);
        set(11, 3, 12, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(18, 3, 12, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Лестница на 2 этаж
        for (int i = 0; i < 5; i++) {
            set(24, i, 15 - i, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            set(23, i, 15 - i, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            set(24, 4, 15 - i, Blocks.AIR); set(23, 4, 15 - i, Blocks.AIR);
        }

        // 2 этаж: стены комнат 201 (ты) и 202 (жертва)
        fill(13, 5, 5, 13, 8, 17, Blocks.SPRUCE_PLANKS);
        fill(5, 5, 13, 21, 8, 13, Blocks.SPRUCE_PLANKS);
        door(9, 5, 13, Blocks.SPRUCE_DOOR, Direction.NORTH);
        door(17, 5, 13, Blocks.SPRUCE_DOOR, Direction.NORTH);
        set(13, 8, 15, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Номер 201 (разгромленный номер детектива)
        bed(6, 5, 6, Direction.NORTH);
        placeMod(8, 5, 5, "realinteract:nightstand", Direction.SOUTH, Blocks.BARREL);
        placeMod(11, 5, 5, "realinteract:wardrobe", Direction.SOUTH, Blocks.BARREL);
        placeMod(6, 5, 11, "realinteract:dresser", Direction.EAST, Blocks.CHEST);
        placeMod(11, 5, 10, "realinteract:table", Direction.WEST, Blocks.CRAFTING_TABLE);
        placeMod(10, 5, 10, "realinteract:chair", Direction.EAST, Blocks.SPRUCE_STAIRS);
        noteChest(6, 5, 9, Direction.EAST, "Утреннее письмо: ты не помнишь вчерашний вечер", "drunkenness:absinthe");
        set(9, 8, 8, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Номер 202 (номер жертвы)
        bed(19, 5, 6, Direction.NORTH);
        placeMod(17, 5, 5, "realinteract:nightstand", Direction.SOUTH, Blocks.BARREL);
        placeMod(14, 5, 5, "realinteract:wardrobe", Direction.SOUTH, Blocks.BARREL);
        placeMod(15, 5, 10, "realinteract:dresser", Direction.EAST, Blocks.CHEST);
        placeMod(19, 5, 11, "realinteract:table", Direction.WEST, Blocks.CRAFTING_TABLE);
        placeMod(18, 5, 11, "realinteract:chair", Direction.EAST, Blocks.SPRUCE_STAIRS);
        noteChest(14, 5, 9, Direction.EAST, "Запись: «Не ходи на склад после полуночи»", "minecraft:paper");
        set(17, 8, 8, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }
}
