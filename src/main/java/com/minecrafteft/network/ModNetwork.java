package com.minecrafteft.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import com.minecrafteft.MinecraftEFTMod;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "35";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(MinecraftEFTMod.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private ModNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(SkinPacket.class,19,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(SkinPacket::encode).decoder(SkinPacket::new).consumerMainThread(SkinPacket::handle).add();
        CHANNEL.messageBuilder(com.minecrafteft.social.SocialActionPacket.class,17,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(com.minecrafteft.social.SocialActionPacket::encode).decoder(com.minecrafteft.social.SocialActionPacket::new)
                .consumerMainThread(com.minecrafteft.social.SocialActionPacket::handle).add();
        CHANNEL.messageBuilder(com.minecrafteft.social.SocialSyncPacket.class,18,net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(com.minecrafteft.social.SocialSyncPacket::encode).decoder(com.minecrafteft.social.SocialSyncPacket::new)
                .consumerNetworkThread(com.minecrafteft.social.SocialSyncPacket::handle).add();
        CHANNEL.messageBuilder(com.minecrafteft.stash.CaseWindowActionPacket.class,15,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(com.minecrafteft.stash.CaseWindowActionPacket::encode).decoder(com.minecrafteft.stash.CaseWindowActionPacket::new)
                .consumerMainThread(com.minecrafteft.stash.CaseWindowActionPacket::handle).add();
        CHANNEL.messageBuilder(com.minecrafteft.stash.CaseWindowSyncPacket.class,16,net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(com.minecrafteft.stash.CaseWindowSyncPacket::encode).decoder(com.minecrafteft.stash.CaseWindowSyncPacket::new)
                .consumerNetworkThread(com.minecrafteft.stash.CaseWindowSyncPacket::handle).add();
        CHANNEL.messageBuilder(com.minecrafteft.economy.MoneySplitPacket.class,14,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(com.minecrafteft.economy.MoneySplitPacket::encode).decoder(com.minecrafteft.economy.MoneySplitPacket::new)
                .consumerMainThread(com.minecrafteft.economy.MoneySplitPacket::handle).add();
        CHANNEL.messageBuilder(SkillActionPacket.class,13,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(SkillActionPacket::encode).decoder(SkillActionPacket::new).consumerMainThread(SkillActionPacket::handle).add();
        CHANNEL.messageBuilder(CreativeCatalogPacket.class,12,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(CreativeCatalogPacket::encode).decoder(CreativeCatalogPacket::new).consumerMainThread(CreativeCatalogPacket::handle).add();
        CHANNEL.messageBuilder(com.minecrafteft.farming.CrateActionPacket.class,11,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(com.minecrafteft.farming.CrateActionPacket::encode).decoder(com.minecrafteft.farming.CrateActionPacket::new)
                .consumerMainThread(com.minecrafteft.farming.CrateActionPacket::handle).add();
        CHANNEL.messageBuilder(ProfileSyncPacket.class,9,net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ProfileSyncPacket::encode).decoder(ProfileSyncPacket::new).consumerMainThread(ProfileSyncPacket::handle).add();
        CHANNEL.messageBuilder(ProfileLevelPacket.class,10,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(ProfileLevelPacket::encode).decoder(ProfileLevelPacket::new).consumerMainThread(ProfileLevelPacket::handle).add();
        CHANNEL.messageBuilder(SprintRestartPacket.class,8,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(SprintRestartPacket::encode).decoder(SprintRestartPacket::new).consumerMainThread(SprintRestartPacket::handle).add();
        CHANNEL.messageBuilder(StatusSyncPacket.class,7,net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StatusSyncPacket::encode).decoder(StatusSyncPacket::new).consumerMainThread(StatusSyncPacket::handle).add();
        CHANNEL.messageBuilder(OpenStashPacket.class, 0)
                .encoder(OpenStashPacket::encode)
                .decoder(OpenStashPacket::new)
                .consumerMainThread(OpenStashPacket::handle)
                .add();
        CHANNEL.messageBuilder(ScrollStashPacket.class, 1)
                .encoder(ScrollStashPacket::encode)
                .decoder(ScrollStashPacket::new)
                .consumerMainThread(ScrollStashPacket::handle)
                .add();
        CHANNEL.messageBuilder(VitalSyncPacket.class, 2, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(VitalSyncPacket::encode)
                .decoder(VitalSyncPacket::new)
                .consumerMainThread(VitalSyncPacket::handle)
                .add();
        CHANNEL.messageBuilder(LoadoutActionPacket.class,3,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(LoadoutActionPacket::encode).decoder(LoadoutActionPacket::new).consumerMainThread(LoadoutActionPacket::handle).add();
        CHANNEL.messageBuilder(CreativeBackpackPacket.class,5,net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(CreativeBackpackPacket::encode).decoder(CreativeBackpackPacket::new).consumerMainThread(CreativeBackpackPacket::handle).add();
        CHANNEL.messageBuilder(BackpackAppearancePacket.class,6,net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BackpackAppearancePacket::encode).decoder(BackpackAppearancePacket::new).consumerMainThread(BackpackAppearancePacket::handle).add();
        CHANNEL.messageBuilder(LoadoutSyncPacket.class,4,net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(LoadoutSyncPacket::encode).decoder(LoadoutSyncPacket::new).consumerMainThread(LoadoutSyncPacket::handle).add();
    }
}
