package ru.vmod;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

@Mod(
    modid = "vmod",
    name = "VMod Voice",
    version = "1.0",
    acceptedMinecraftVersions = "[1.12.2]"
)
public class VMod {

    public static SimpleNetworkWrapper NET;

    @SidedProxy(
        clientSide = "ru.vmod.ClientProxy",
        serverSide = "ru.vmod.CommonProxy"
    )
    public static CommonProxy PROXY;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {

        NET = NetworkRegistry.INSTANCE.newSimpleChannel("vmod");

        NET.registerMessage(
            Packets.VoiceHandler.class,
            Packets.Voice.class,
            0,
            Side.SERVER
        );

        NET.registerMessage(
            Packets.CtrlHandler.class,
            Packets.Ctrl.class,
            1,
            Side.SERVER
        );

        NET.registerMessage(
            Packets.PlayHandler.class,
            Packets.Play.class,
            2,
            Side.CLIENT
        );

        MinecraftForge.EVENT_BUS.register(new Server());

        PROXY.init();
    }
}