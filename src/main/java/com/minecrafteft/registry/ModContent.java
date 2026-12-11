package com.minecrafteft.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.block.PersonalStashBlock;
import com.minecrafteft.block.PersonalStashBlockEntity;
import com.minecrafteft.block.ContainerPartBlock;
import com.minecrafteft.medical.InjectorItem;
import com.minecrafteft.stash.StashMenu;
import com.minecrafteft.stash.StashTier;

public final class ModContent {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MinecraftEFTMod.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.item.Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MinecraftEFTMod.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MinecraftEFTMod.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MinecraftEFTMod.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MinecraftEFTMod.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,MinecraftEFTMod.MOD_ID);
    public static final RegistryObject<InjectorItem> MORPHINE=registerInjector(InjectorItem.Kind.MORPHINE);
    public static final RegistryObject<InjectorItem> PROPITAL=registerInjector(InjectorItem.Kind.PROPITAL);
    public static final RegistryObject<InjectorItem> ZAGUSTIN=registerInjector(InjectorItem.Kind.ZAGUSTIN);
    public static final RegistryObject<InjectorItem> SJ6=registerInjector(InjectorItem.Kind.SJ6);
    public static final RegistryObject<InjectorItem> ETG_CHANGE=registerInjector(InjectorItem.Kind.ETG_CHANGE);
    public static final RegistryObject<InjectorItem> ADRENALINE=registerInjector(InjectorItem.Kind.ADRENALINE);
    public static final RegistryObject<net.minecraft.world.item.Item> ALU_SPLINT=ITEMS.register("alu_splint",()->new com.minecrafteft.status.SimpleTreatmentItem(true));
    public static final RegistryObject<net.minecraft.world.item.Item> ANALGIN=ITEMS.register("analgin_painkillers",()->new com.minecrafteft.status.SimpleTreatmentItem(false));
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.minecrafteft.status.BloodMarkEntity>> BLOOD_MARK=
            ENTITIES.register("blood_mark",()->net.minecraft.world.entity.EntityType.Builder
                    .<com.minecrafteft.status.BloodMarkEntity>of(com.minecrafteft.status.BloodMarkEntity::new,net.minecraft.world.entity.MobCategory.MISC)
                    .sized(.7F,.02F).clientTrackingRange(10).updateInterval(60).noSummon().build("minecrafteft:blood_mark"));
    public static final RegistryObject<net.minecraft.world.item.Item> IFAK_MEDIKIT =
            ITEMS.register("ifak_medikit", () -> new com.minecrafteft.medical.MedikitItem(com.minecrafteft.medical.MedikitType.IFAK));
    public static final RegistryObject<net.minecraft.world.item.Item> SALEWA_MEDIKIT =
            ITEMS.register("salewa_medikit", () -> new com.minecrafteft.medical.MedikitItem(com.minecrafteft.medical.MedikitType.SALEWA));
    public static final RegistryObject<net.minecraft.world.item.Item> AFAK_MEDIKIT =
            ITEMS.register("afak_medikit", () -> new com.minecrafteft.medical.MedikitItem(com.minecrafteft.medical.MedikitType.AFAK));
    public static final RegistryObject<net.minecraft.world.item.Item> CAR_MEDIKIT =
            ITEMS.register("car_medikit", () -> new com.minecrafteft.medical.MedikitItem(com.minecrafteft.medical.MedikitType.CAR));
    public static final RegistryObject<net.minecraft.world.item.Item> AI2_MEDIKIT =
            ITEMS.register("ai2_medikit",com.minecrafteft.medical.Ai2MedikitItem::new);
    public static final RegistryObject<com.minecrafteft.inventory.DayPackItem> BLACKJACK =
            ITEMS.register("blackjack_50", () -> new com.minecrafteft.inventory.DayPackItem(
                    new com.minecrafteft.inventory.StorageEquipment.Size(6,7),new com.minecrafteft.inventory.StorageEquipment.Size(5,7),"blackjack_50",
                    new com.minecrafteft.inventory.DayPackItem.Wear(.32F,.30F,1.18F,0)));
    public static final RegistryObject<com.minecrafteft.inventory.DayPackItem> TAKEDOWN_SLING =
            ITEMS.register("hazard4_takedown_sling", () -> new com.minecrafteft.inventory.DayPackItem(
                    new com.minecrafteft.inventory.StorageEquipment.Size(3,8),new com.minecrafteft.inventory.StorageEquipment.Size(3,7),"hazard4_takedown",
                    new com.minecrafteft.inventory.DayPackItem.Wear(com.minecrafteft.client.TakedownBagShape.WORN_DOWN,com.minecrafteft.client.TakedownBagShape.WORN_BACK,1,com.minecrafteft.client.TakedownBagShape.WORN_ROLL)));
    public static final RegistryObject<com.minecrafteft.inventory.DayPackItem> TACTICAL_SLING =
            ITEMS.register("tactical_sling_khaki", () -> new com.minecrafteft.inventory.DayPackItem(
                    new com.minecrafteft.inventory.StorageEquipment.Size(3,2),new com.minecrafteft.inventory.StorageEquipment.Size(3,3),"tactical_sling",
                    new com.minecrafteft.inventory.DayPackItem.Wear(com.minecrafteft.client.TacticalSlingShape.WORN_DOWN,com.minecrafteft.client.TacticalSlingShape.WORN_BACK,1,com.minecrafteft.client.TacticalSlingShape.WORN_ROLL)));
    public static final RegistryObject<com.minecrafteft.inventory.DayPackItem> DAY_PACK =
            ITEMS.register("lbt_8005a_day_pack", com.minecrafteft.inventory.DayPackItem::new);
    public static final RegistryObject<net.minecraft.world.item.Item> DOGTAG =
            ITEMS.register("basic_dogtag",com.minecrafteft.inventory.DogtagItem::new);
    public static final RegistryObject<net.minecraft.world.item.Item> SOPPO_DOGTAG =
            ITEMS.register("soppo_dogtag",com.minecrafteft.inventory.SoppoDogtagItem::new);
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.minecrafteft.corpse.CorpseEntity>> CORPSE =
            ENTITIES.register("player_corpse",()->net.minecraft.world.entity.EntityType.Builder
                    .<com.minecrafteft.corpse.CorpseEntity>of(com.minecrafteft.corpse.CorpseEntity::new,net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1.8F,.55F).clientTrackingRange(10).updateInterval(20).noSummon().build("minecrafteft:player_corpse"));
    public static final RegistryObject<MenuType<com.minecrafteft.corpse.CorpseMenu>> CORPSE_MENU =
            MENUS.register("corpse_loot",()->IForgeMenuType.create(com.minecrafteft.corpse.CorpseMenu::new));
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.minecrafteft.block.StashSeatEntity>> STASH_SEAT =
            ENTITIES.register("stash_seat",()->net.minecraft.world.entity.EntityType.Builder
                    .<com.minecrafteft.block.StashSeatEntity>of(com.minecrafteft.block.StashSeatEntity::new,net.minecraft.world.entity.MobCategory.MISC)
                    .sized(.01F,.01F).clientTrackingRange(8).noSave().noSummon().build("minecrafteft:stash_seat"));

    public static final RegistryObject<PersonalStashBlock> STASH_TIER_1 = registerStash("personal_stash_1", StashTier.ONE);
    public static final RegistryObject<PersonalStashBlock> STASH_TIER_2 = registerStash("personal_stash_2", StashTier.TWO);
    public static final RegistryObject<PersonalStashBlock> STASH_TIER_3 = registerStash("personal_stash_3", StashTier.THREE);
    public static final RegistryObject<PersonalStashBlock> STASH_TIER_4 = registerStash("personal_stash_4", StashTier.FOUR);
    public static final RegistryObject<ContainerPartBlock> STASH_PART = BLOCKS.register("stash_container_part", ContainerPartBlock::new);
    public static final RegistryObject<com.minecrafteft.block.WeaponCaseBlock> WEAPON_CASE =
            BLOCKS.register("large_weapon_case", com.minecrafteft.block.WeaponCaseBlock::new);
    public static final RegistryObject<com.minecrafteft.block.WeaponCasePartBlock> WEAPON_CASE_PART =
            BLOCKS.register("weapon_case_part", com.minecrafteft.block.WeaponCasePartBlock::new);
    public static final RegistryObject<net.minecraft.world.item.Item> WEAPON_CASE_ITEM = ITEMS.register("large_weapon_case",
            () -> new com.minecrafteft.block.WeaponCaseItem(WEAPON_CASE.get()));
    public static final RegistryObject<com.minecrafteft.block.WeaponCaseBlock> SMALL_WEAPON_CASE = registerCase(com.minecrafteft.block.WeaponCaseKind.STANDARD);
    public static final RegistryObject<com.minecrafteft.block.WeaponCaseBlock> AR_TEAM_CASE = registerCase(com.minecrafteft.block.WeaponCaseKind.AR_TEAM);
    public static final RegistryObject<com.minecrafteft.block.WeaponCaseBlock> ELMO_CASE = registerCase(com.minecrafteft.block.WeaponCaseKind.ELMO);
    public static final RegistryObject<com.minecrafteft.block.WeaponCaseBlock> HIDE404_CASE = registerCase(com.minecrafteft.block.WeaponCaseKind.HIDE404);
    public static final RegistryObject<com.minecrafteft.block.WeaponCaseBlock> COMMON_WEAPON_CASE = registerCase(com.minecrafteft.block.WeaponCaseKind.COMMON);
    public static final RegistryObject<BlockEntityType<com.minecrafteft.block.WeaponCaseBlockEntity>> WEAPON_CASE_ENTITY =
            BLOCK_ENTITIES.register("large_weapon_case", () -> BlockEntityType.Builder.of(
                    com.minecrafteft.block.WeaponCaseBlockEntity::new, WEAPON_CASE.get(), SMALL_WEAPON_CASE.get(),
                    AR_TEAM_CASE.get(), ELMO_CASE.get(), HIDE404_CASE.get(), COMMON_WEAPON_CASE.get()).build(null));

    public static final RegistryObject<com.minecrafteft.block.SecureContainerBlock> SECURE_CONTAINER_BLOCK =
            BLOCKS.register("secure_container_alpha", com.minecrafteft.block.SecureContainerBlock::new);
    public static final RegistryObject<com.minecrafteft.inventory.SecureContainerItem> SECURE_CONTAINER =
            ITEMS.register("secure_container_alpha", () -> new com.minecrafteft.inventory.SecureContainerItem(SECURE_CONTAINER_BLOCK.get(),
                    new com.minecrafteft.inventory.StorageEquipment.Size(2,2),new com.minecrafteft.inventory.StorageEquipment.Size(2,2),"secure_container_alpha"));
    public static final RegistryObject<BlockEntityType<com.minecrafteft.block.SecureContainerBlockEntity>> SECURE_CONTAINER_ENTITY =
            BLOCK_ENTITIES.register("secure_container_alpha", () -> BlockEntityType.Builder.of(
                    com.minecrafteft.block.SecureContainerBlockEntity::new, SECURE_CONTAINER_BLOCK.get()).build(null));

    public static final RegistryObject<BlockEntityType<PersonalStashBlockEntity>> STASH_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("personal_stash", () -> BlockEntityType.Builder.of(
                    PersonalStashBlockEntity::new,
                    STASH_TIER_1.get(), STASH_TIER_2.get(), STASH_TIER_3.get(), STASH_TIER_4.get()).build(null));

    public static final RegistryObject<MenuType<StashMenu>> STASH_MENU =
            MENUS.register("personal_stash", () -> IForgeMenuType.create(StashMenu::new));
    public static final RegistryObject<MenuType<com.minecrafteft.inventory.LoadoutMenu>> LOADOUT_MENU =
            MENUS.register("loadout", () -> new MenuType<>(com.minecrafteft.inventory.LoadoutMenu::new,net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<com.minecrafteft.inventory.PortableBackpackMenu>> PORTABLE_BACKPACK_MENU =
            MENUS.register("portable_backpack", () -> IForgeMenuType.create(com.minecrafteft.inventory.PortableBackpackMenu::new));

    public static final RegistryObject<com.minecrafteft.farming.SupplyCrateBlock> SUPPLY_CRATE =
            BLOCKS.register("supply_crate",com.minecrafteft.farming.SupplyCrateBlock::new);
    public static final RegistryObject<BlockItem> SUPPLY_CRATE_ITEM = ITEMS.register("supply_crate",
            ()->new com.minecrafteft.farming.SupplyCrateItem(SUPPLY_CRATE.get()));
    public static final RegistryObject<com.minecrafteft.farming.SupplyCrateBlock> TOOL_CRATE =
            BLOCKS.register("tool_crate",()->new com.minecrafteft.farming.SupplyCrateBlock(com.minecrafteft.farming.CrateMarking.TOOLS));
    public static final RegistryObject<com.minecrafteft.farming.SupplyCrateBlock> RATION_CRATE =
            BLOCKS.register("ration_crate",()->new com.minecrafteft.farming.SupplyCrateBlock(com.minecrafteft.farming.CrateMarking.RATIONS));
    public static final RegistryObject<com.minecrafteft.farming.SupplyCrateBlock> MEDICAL_CRATE =
            BLOCKS.register("medical_crate",()->new com.minecrafteft.farming.SupplyCrateBlock(com.minecrafteft.farming.CrateMarking.MEDICAL));
    public static final RegistryObject<BlockItem> TOOL_CRATE_ITEM = ITEMS.register("tool_crate",
            ()->new com.minecrafteft.farming.SupplyCrateItem(TOOL_CRATE.get()));
    public static final RegistryObject<BlockItem> RATION_CRATE_ITEM = ITEMS.register("ration_crate",
            ()->new com.minecrafteft.farming.SupplyCrateItem(RATION_CRATE.get()));
    public static final RegistryObject<BlockItem> MEDICAL_CRATE_ITEM = ITEMS.register("medical_crate",
            ()->new com.minecrafteft.farming.SupplyCrateItem(MEDICAL_CRATE.get()));
    public static final RegistryObject<com.minecrafteft.farming.LootBoxBlock> SAFE_BLOCK =
            BLOCKS.register("safe",()->new com.minecrafteft.farming.LootBoxBlock(com.minecrafteft.farming.LootBoxKind.SAFE));
    public static final RegistryObject<com.minecrafteft.farming.LootBoxBlock> TOOLBOX_BLOCK =
            BLOCKS.register("toolbox",()->new com.minecrafteft.farming.LootBoxBlock(com.minecrafteft.farming.LootBoxKind.TOOLBOX));
    public static final RegistryObject<com.minecrafteft.farming.LootBoxBlock> AMMO_BOX_BLOCK =
            BLOCKS.register("ammo_box",()->new com.minecrafteft.farming.LootBoxBlock(com.minecrafteft.farming.LootBoxKind.AMMO_BOX));
    public static final RegistryObject<BlockItem> SAFE = ITEMS.register("safe",
            ()->new com.minecrafteft.farming.LootBoxItem(SAFE_BLOCK.get()));
    public static final RegistryObject<BlockItem> TOOLBOX = ITEMS.register("toolbox",
            ()->new com.minecrafteft.farming.LootBoxItem(TOOLBOX_BLOCK.get()));
    public static final RegistryObject<BlockItem> AMMO_BOX = ITEMS.register("ammo_box",
            ()->new com.minecrafteft.farming.LootBoxItem(AMMO_BOX_BLOCK.get()));
    /** Registry id "safe" kept from the first safe build so placed safes keep their block entity. */
    public static final RegistryObject<BlockEntityType<com.minecrafteft.farming.LootBoxEntity>> LOOT_BOX_ENTITY =
            BLOCK_ENTITIES.register("safe",()->BlockEntityType.Builder.of(com.minecrafteft.farming.LootBoxEntity::new,
                    SAFE_BLOCK.get(),TOOLBOX_BLOCK.get(),AMMO_BOX_BLOCK.get()).build(null));
    /** In-game currency "마인": banknote bundle holding up to 1,000,000 in its tag. */
    public static final RegistryObject<com.minecrafteft.economy.MoneyItem> MONEY = ITEMS.register("mine",com.minecrafteft.economy.MoneyItem::new);
    public static final RegistryObject<net.minecraft.world.item.Item> TACTICAL_PHONE = ITEMS.register("tactical_phone",com.minecrafteft.phone.PhoneItem::new);
    public static final RegistryObject<net.minecraft.world.item.Item> SOPPO_PHONE = ITEMS.register("soppo_phone",()->new com.minecrafteft.phone.PhoneItem(com.minecrafteft.phone.PhoneItem.Model.SOPPO));
    public static final RegistryObject<net.minecraft.world.item.Item> FOLD_PHONE = ITEMS.register("fold_phone",()->new com.minecrafteft.phone.PhoneItem(com.minecrafteft.phone.PhoneItem.Model.FOLD));
    public static final RegistryObject<net.minecraft.world.item.Item> SOPPO_FOLD_PHONE = ITEMS.register("soppo_fold_phone",()->new com.minecrafteft.phone.PhoneItem(com.minecrafteft.phone.PhoneItem.Model.SOPPO_FOLD));
    public static final RegistryObject<net.minecraft.world.item.Item> FODS = ITEMS.register("fods",
            ()->new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    public static final RegistryObject<BlockEntityType<com.minecrafteft.farming.SupplyCrateEntity>> SUPPLY_CRATE_ENTITY =
            BLOCK_ENTITIES.register("supply_crate",()->BlockEntityType.Builder.of(com.minecrafteft.farming.SupplyCrateEntity::new,
                    SUPPLY_CRATE.get(),TOOL_CRATE.get(),RATION_CRATE.get(),MEDICAL_CRATE.get()).build(null));
    public static final RegistryObject<com.minecrafteft.farming.DrawerBlock> DRAWER_BLOCK =
            BLOCKS.register("drawer",com.minecrafteft.farming.DrawerBlock::new);
    public static final RegistryObject<com.minecrafteft.farming.DrawerPartBlock> DRAWER_PART =
            BLOCKS.register("drawer_part",com.minecrafteft.farming.DrawerPartBlock::new);
    public static final RegistryObject<net.minecraft.world.item.Item> DRAWER = ITEMS.register("drawer",
            ()->new com.minecrafteft.farming.DrawerItem(DRAWER_BLOCK.get()));
    public static final RegistryObject<BlockEntityType<com.minecrafteft.farming.DrawerEntity>> DRAWER_ENTITY =
            BLOCK_ENTITIES.register("drawer",()->BlockEntityType.Builder.of(com.minecrafteft.farming.DrawerEntity::new,DRAWER_BLOCK.get()).build(null));
    public static final RegistryObject<MenuType<com.minecrafteft.farming.SupplyCrateMenu>> SUPPLY_CRATE_MENU =
            MENUS.register("supply_crate",()->IForgeMenuType.create(com.minecrafteft.farming.SupplyCrateMenu::new));

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(net.minecraft.network.chat.Component.translatable("itemGroup.minecrafteft"))
                    .icon(() -> new ItemStack(STASH_TIER_1.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(STASH_TIER_1.get());
                        output.accept(STASH_TIER_2.get());
                        output.accept(STASH_TIER_3.get());
                        output.accept(STASH_TIER_4.get());
                        output.accept(SUPPLY_CRATE_ITEM.get());output.accept(TOOL_CRATE_ITEM.get());output.accept(RATION_CRATE_ITEM.get());output.accept(MEDICAL_CRATE_ITEM.get());
                        output.accept(DRAWER.get());for(int amount:new int[]{1_000,100_000,1_000_000}) output.accept(com.minecrafteft.economy.MoneyItem.of(MONEY.get(),amount));
                        output.accept(SAFE.get());output.accept(TOOLBOX.get());output.accept(AMMO_BOX.get());output.accept(FODS.get());
                        output.accept(WEAPON_CASE_ITEM.get());
                        output.accept(COMMON_WEAPON_CASE.get());
                        output.accept(SMALL_WEAPON_CASE.get());
                        output.accept(AR_TEAM_CASE.get());
                        output.accept(ELMO_CASE.get());
                        output.accept(HIDE404_CASE.get());
                        output.accept(AI2_MEDIKIT.get());
                        output.accept(CAR_MEDIKIT.get());
                        output.accept(IFAK_MEDIKIT.get());
                        output.accept(SALEWA_MEDIKIT.get());
                        output.accept(AFAK_MEDIKIT.get());
                        output.accept(ALU_SPLINT.get());output.accept(ANALGIN.get());
                        output.accept(MORPHINE.get());output.accept(PROPITAL.get());output.accept(ZAGUSTIN.get());output.accept(SJ6.get());
                        output.accept(ETG_CHANGE.get());output.accept(ADRENALINE.get());
                        output.accept(SECURE_CONTAINER.get());
                        output.accept(DOGTAG.get());
                        output.accept(SOPPO_DOGTAG.get());
                        output.accept(TACTICAL_PHONE.get());
                        output.accept(SOPPO_PHONE.get());
                        output.accept(FOLD_PHONE.get());
                        output.accept(SOPPO_FOLD_PHONE.get());
                        output.accept(TACTICAL_SLING.get());
                        output.accept(DAY_PACK.get());
                        output.accept(TAKEDOWN_SLING.get());
                        output.accept(BLACKJACK.get());
                    }).build());

    private ModContent() {}

    private static RegistryObject<InjectorItem> registerInjector(InjectorItem.Kind kind) {
        return ITEMS.register(kind.id(), () -> new InjectorItem(kind));
    }

    private static RegistryObject<com.minecrafteft.block.WeaponCaseBlock> registerCase(com.minecrafteft.block.WeaponCaseKind kind) {
        var block = BLOCKS.register(kind.id(), () -> new com.minecrafteft.block.WeaponCaseBlock(kind));
        ITEMS.register(kind.id(), () -> new com.minecrafteft.block.WeaponCaseItem(block.get()));
        return block;
    }

    private static RegistryObject<PersonalStashBlock> registerStash(String name, StashTier tier) {
        RegistryObject<PersonalStashBlock> block = BLOCKS.register(name, () -> new PersonalStashBlock(tier));
        ITEMS.register(name, () -> new BlockItem(block.get(), new net.minecraft.world.item.Item.Properties()));
        return block;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        TABS.register(modBus);
        ENTITIES.register(modBus);
    }
}
