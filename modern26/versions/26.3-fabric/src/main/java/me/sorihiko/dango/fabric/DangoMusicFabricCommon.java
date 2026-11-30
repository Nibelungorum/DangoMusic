package me.sorihiko.dango.fabric;

import net.fabricmc.api.ModInitializer;

/** 两端共用入口：专用服务器只初始化一起听网络，不启动客户端播放器。 */
public class DangoMusicFabricCommon implements ModInitializer {
    @Override
    public void onInitialize() {
        PartyNetwork.register();
    }
}
