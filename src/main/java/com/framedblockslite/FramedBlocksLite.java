package com.framedblockslite;

import com.framedblockslite.network.ModNetworking;
import com.framedblockslite.registry.ModBlocks;
import com.framedblockslite.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FramedBlocksLite implements ModInitializer {
  public static final String MOD_ID = "framedblockslite";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  @Override
  public void onInitialize() {
    ModBlocks.initialize();
    ModItems.initialize();
    ModNetworking.initialize();
    LOGGER.info("Initialized FramedBlocks Lite for Fabric 26.3 ({} framed blocks)", ModBlocks.getAllFramedBlocks().size());
  }
}
