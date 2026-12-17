package dev.cjber.zombiegolems.capture;

import java.io.File;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientAdvancementManager;
import net.minecraft.client.tutorial.TutorialStep;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPreset;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeX11;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Scripted client capture mode used by scripts/capture.sh. It runs only when ZOMBIEGOLEMS_CAPTURE
 * is set and lives in the test-only capture source set, outside the published jar.
 */
public final class CaptureClient implements ClientModInitializer {
  private static final Logger LOGGER = LoggerFactory.getLogger("zombiegolems-capture");
  private static final String WORLD_DIRECTORY = "zombie-golems-capture";
  private static final long WORLD_SEED = 20261217L;
  private static final double EYE_HEIGHT = 1.62;
  private static final int AREA = 12;

  private enum Scene {
    ZOMBIE_GOLEM,
    IRON_GOLEM_DUEL,
    INFECTED_CORE_TOOLTIP,
    ADVANCEMENTS
  }

  private record Shot(
      String name, Scene scene, boolean ui, boolean showHud, int settleTicks, int captureTicks) {}

  private static final List<Shot> SHOTS =
      List.of(
          new Shot("zombie-golem", Scene.ZOMBIE_GOLEM, false, false, 70, 30),
          new Shot("iron-golem-vs-zombie-golem", Scene.IRON_GOLEM_DUEL, false, false, 70, 30),
          new Shot("infected-core-tooltip", Scene.INFECTED_CORE_TOOLTIP, true, false, 60, 40),
          new Shot("advancements", Scene.ADVANCEMENTS, true, false, 80, 40));

  private static boolean enabled;
  private static int state;
  private static int ticks;
  private static int shotIndex;
  private static int stage;
  private static int groundY;
  private static int surface;
  private static boolean groundFound;
  private static File pendingFile;
  private static String pendingName;
  private static int screenshotTicks;

  public CaptureClient() {}

  @Override
  public void onInitializeClient() {
    enabled = System.getenv("ZOMBIEGOLEMS_CAPTURE") != null;
    if (enabled) {
      ClientTickEvents.END_CLIENT_TICK.register(CaptureClient::tick);
    }
  }

  private static void tick(MinecraftClient client) {
    if (!enabled || state == 4) {
      return;
    }
    ticks++;
    if (ticks > 12000) {
      fail(client, "Timed out in state " + state + " stage " + stage);
      return;
    }
    switch (state) {
      case 0 -> tickCreateWorld(client);
      case 1 -> {
        if (client.player != null && client.world != null && client.getServer() != null) {
          client.options.pauseOnLostFocus = false;
          client.options.tutorialStep = TutorialStep.NONE;
          client.getTutorialManager().setStep(TutorialStep.NONE);
          state = 2;
          ticks = 0;
          shotIndex = 0;
          stage = 0;
        }
      }
      case 2 -> tickScene(client);
      case 3 -> {
        if (ticks >= 20) {
          client.scheduleStop();
          state = 4;
        }
      }
      default -> {}
    }
  }

  private static void tickCreateWorld(MinecraftClient client) {
    if (ticks == 25) {
      client.getWindow().setWindowedSize(1600, 900);
      client.options.tutorialStep = TutorialStep.NONE;
      client.getTutorialManager().setStep(TutorialStep.NONE);
    }
    if (ticks > 60
        && client.currentScreen != null
        && client.getOverlay() == null
        && client.world == null) {
      try {
        GameRules rules = new GameRules();
        rules.get(GameRules.DO_DAYLIGHT_CYCLE).set(false, null);
        rules.get(GameRules.DO_WEATHER_CYCLE).set(false, null);
        rules.get(GameRules.DO_MOB_SPAWNING).set(false, null);
        LevelInfo levelInfo =
            new LevelInfo(
                WORLD_DIRECTORY,
                GameMode.SURVIVAL,
                false,
                Difficulty.NORMAL,
                true,
                rules,
                DataConfiguration.SAFE_MODE);
        client
            .createIntegratedServerLoader()
            .createAndStart(
                WORLD_DIRECTORY,
                levelInfo,
                new GeneratorOptions(WORLD_SEED, false, false),
                CaptureClient::flatDimensions,
                null);
      } catch (RuntimeException exception) {
        fail(client, "Could not create the capture world: " + exception);
      }
      state = 1;
      ticks = 0;
    }
  }

  private static net.minecraft.world.dimension.DimensionOptionsRegistryHolder flatDimensions(
      DynamicRegistryManager registries) {
    Registry<WorldPreset> presets = registries.get(RegistryKeys.WORLD_PRESET);
    return presets.getOrThrow(WorldPresets.FLAT).createDimensionsRegistryHolder();
  }

  private static void tickScene(MinecraftClient client) {
    IntegratedServer server = client.getServer();
    if (server == null || client.player == null) {
      return;
    }
    if (shotIndex >= SHOTS.size()) {
      LOGGER.info("Zombie Golems screenshots captured");
      state = 3;
      ticks = 0;
      return;
    }
    Shot shot = SHOTS.get(shotIndex);
    switch (stage) {
      case 0 -> {
        if (ticks < 10) {
          return;
        }
        client.setScreen(null);
        client.options.hudHidden = true;
        client.options.tutorialStep = TutorialStep.NONE;
        client.getTutorialManager().setStep(TutorialStep.NONE);
        client.getToastManager().clear();
        client.inGameHud.getChatHud().clear(true);
        runSetup(client, server, shot);
        stage = 1;
        ticks = 0;
      }
      case 1 -> {
        if (ticks == 5) {
          server.executeSync(() -> {
            execute(server, "kill @e[type=minecraft:item]");
            execute(server, "kill @e[type=minecraft:experience_orb]");
          });
        }
        if (ticks < shot.settleTicks()) {
          return;
        }
        frameShot(client, server, shot);
        stage = 2;
        ticks = 0;
      }
      case 2 -> {
        if (shot.ui()) {
          if (ticks == 2) {
            openUi(client, shot);
          }
          if (ticks == 8) {
            hoverUi(client, shot);
          }
          if (ticks == 20) {
            LOGGER.info("Mouse at {},{} after hover", client.mouse.getX(), client.mouse.getY());
          }
          if (ticks == shot.captureTicks() - 8) {
            client.getToastManager().clear();
            client.inGameHud.getChatHud().clear(true);
          }
        }
        if (ticks < shot.captureTicks()) {
          return;
        }
        if (shot.ui()) {
          client.getToastManager().clear();
          client.inGameHud.getChatHud().clear(true);
        }
        beginScreenshot(client, shot.name() + ".png");
        stage = 3;
        ticks = 0;
      }
      case 3 -> {
        if (!screenshotReady()) {
          return;
        }
        shotIndex++;
        stage = 0;
        ticks = 0;
      }
      default -> {}
    }
  }

  private static void runSetup(MinecraftClient client, IntegratedServer server, Shot shot) {
    server.executeSync(() -> {
      ServerWorld level = server.getOverworld();
      if (!groundFound) {
        groundY = findGround(level);
        surface = groundY + 1;
        groundFound = true;
      }
      for (String command :
          new String[] {
            "gamerule doDaylightCycle false",
            "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false",
            "gamerule randomTickSpeed 0",
            "gamerule announceAdvancements false",
            "gamerule doFireTick false",
            "time set 6000",
            "weather clear",
            "kill @e[type=!player]",
            "fill -"
                + AREA
                + " "
                + surface
                + " -"
                + AREA
                + " "
                + AREA
                + " "
                + (surface + 10)
                + " "
                + AREA
                + " minecraft:air",
            "fill -"
                + AREA
                + " "
                + (groundY - 2)
                + " -"
                + AREA
                + " "
                + AREA
                + " "
                + (groundY - 2)
                + " "
                + AREA
                + " minecraft:dirt",
            "fill -"
                + AREA
                + " "
                + (groundY - 1)
                + " -"
                + AREA
                + " "
                + AREA
                + " "
                + (groundY - 1)
                + " "
                + AREA
                + " minecraft:dirt",
            "fill -"
                + AREA
                + " "
                + groundY
                + " -"
                + AREA
                + " "
                + AREA
                + " "
                + groundY
                + " "
                + AREA
                + " minecraft:grass_block",
            "gamemode spectator @a",
            "difficulty normal"
          }) {
        execute(server, command);
      }
      switch (shot.scene()) {
        case ZOMBIE_GOLEM -> setupZombieGolem(server);
        case IRON_GOLEM_DUEL -> setupIronGolemDuel(server);
        case INFECTED_CORE_TOOLTIP -> setupTooltip(server);
        case ADVANCEMENTS -> setupAdvancements(server);
      }
    });
    LOGGER.info("Set up scene for {}", shot.name());
  }

  private static void setupZombieGolem(IntegratedServer server) {
    int top = surface + 4;
    String[] commands = {
      "fill -5 " + surface + " -4 5 " + (surface + 3) + " 3 minecraft:air",
      "fill -5 " + top + " -4 5 " + top + " 3 minecraft:oak_planks",
      "fill -5 " + surface + " 3 -5 " + (surface + 3) + " 3 minecraft:oak_log",
      "fill 5 " + surface + " 3 5 " + (surface + 3) + " 3 minecraft:oak_log",
      "fill -5 " + surface + " -4 -5 " + (surface + 3) + " -4 minecraft:oak_log",
      "fill 5 " + surface + " -4 5 " + (surface + 3) + " -4 minecraft:oak_log",
      "fill -4 " + surface + " -4 4 " + (surface + 3) + " -4 minecraft:cobblestone",
      "setblock -3 " + surface + " -4 minecraft:mossy_cobblestone",
      "setblock 2 " + (surface + 1) + " -4 minecraft:mossy_cobblestone",
      "setblock 3 " + (surface + 2) + " -4 minecraft:mossy_cobblestone",
      "setblock -2 " + (surface + 3) + " 1 minecraft:lantern[hanging=true]",
      "setblock 2 " + (surface + 3) + " 1 minecraft:lantern[hanging=true]",
      "setblock -4 " + surface + " 1 minecraft:poppy",
      "setblock 4 " + surface + " 1 minecraft:dandelion",
      "summon zombiegolems:zombie_golem 0.0 "
          + surface
          + " 0.2 {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[0f,0f]}",
      "summon minecraft:zombie_villager -2.1 "
          + surface
          + " 0.5 {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[-8f,0f]}",
      "summon minecraft:zombie_villager -1.2 "
          + surface
          + " -0.5 {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[12f,0f]}",
      "summon minecraft:zombie_villager 1.2 "
          + surface
          + " -0.5 {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[-12f,0f]}",
      "summon minecraft:zombie_villager 2.1 "
          + surface
          + " 0.5 {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[8f,0f]}"
    };
    for (String command : commands) {
      execute(server, command);
    }
  }

  private static void setupIronGolemDuel(IntegratedServer server) {
    double ironX = -1.7;
    double ironZ = 0.1;
    double zombieX = 1.7;
    double zombieZ = -0.1;
    float ironYaw = -55.0F;
    float zombieYaw = 55.0F;
    String[] commands = {
      "fill -5 " + surface + " -4 5 " + (surface + 1) + " -4 minecraft:cobblestone",
      "setblock -4 " + surface + " -4 minecraft:mossy_cobblestone",
      "setblock 2 " + (surface + 1) + " -4 minecraft:mossy_cobblestone",
      "setblock -5 " + surface + " 2 minecraft:poppy",
      "setblock 5 " + surface + " 2 minecraft:poppy",
      "setblock -4 " + surface + " -2 minecraft:short_grass",
      "setblock 4 " + surface + " -2 minecraft:short_grass",
      "setblock -3 " + surface + " 2 minecraft:short_grass",
      "setblock 3 " + surface + " 2 minecraft:short_grass",
      String.format(
          Locale.ROOT,
          "summon minecraft:iron_golem %.2f %d %.2f {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[%.1ff,0f]}",
          ironX,
          surface,
          ironZ,
          ironYaw),
      String.format(
          Locale.ROOT,
          "summon zombiegolems:zombie_golem %.2f %d %.2f {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[%.1ff,0f]}",
          zombieX,
          surface,
          zombieZ,
          zombieYaw)
    };
    for (String command : commands) {
      execute(server, command);
    }
  }

  private static void setupTooltip(IntegratedServer server) {
    execute(server, "gamemode survival @a");
    execute(server, "difficulty peaceful");
    execute(server, "clear @a");
    execute(server, "effect clear @a");
    execute(server, "give @a zombiegolems:infected_core 1");
    execute(server, "fill -2 " + surface + " -3 2 " + surface + " -3 minecraft:poppy");
    execute(server, "setblock 0 " + surface + " 3 minecraft:short_grass");
  }

  private static void setupAdvancements(IntegratedServer server) {
    execute(server, "gamemode survival @a");
    execute(server, "difficulty peaceful");
    execute(server, "clear @a");
    execute(server, "effect clear @a");
    execute(server, "advancement revoke @a only zombiegolems:infected_core");
    execute(server, "advancement revoke @a only zombiegolems:root");
    execute(server, "advancement grant @a only zombiegolems:root");
    execute(server, "advancement grant @a only zombiegolems:infected_core");
    execute(server, "fill -2 " + surface + " -3 2 " + surface + " -3 minecraft:poppy");
    execute(server, "setblock 0 " + surface + " 3 minecraft:short_grass");
  }

  private static void frameShot(MinecraftClient client, IntegratedServer server, Shot shot) {
    server.executeSync(() -> {
      switch (shot.scene()) {
        case ZOMBIE_GOLEM ->
            execute(server, look(0.0, surface + 1.9, 6.2, 0.0, surface + 1.25, 0.2));
        case IRON_GOLEM_DUEL ->
            execute(server, look(0.0, surface + 1.95, 5.4, 0.0, surface + 1.25, 0.0));
        case INFECTED_CORE_TOOLTIP, ADVANCEMENTS ->
            execute(server, look(0.3, surface + 1.62, 4.8, 0.0, surface + 1.35, 0.0));
      }
    });
  }

  private static void openUi(MinecraftClient client, Shot shot) {
    if (client.player == null) {
      return;
    }
    switch (shot.scene()) {
      case INFECTED_CORE_TOOLTIP -> {
        InventoryScreen screen = new InventoryScreen(client.player);
        client.setScreen(screen);
        if (screen.getRecipeBookWidget().isOpen()) {
          screen.getRecipeBookWidget().toggleOpen();
        }
        LOGGER.info("Opened inventory for tooltip shot, {}x{}", screen.width, screen.height);
      }
      case ADVANCEMENTS -> {
        ClientAdvancementManager handler = client.player.networkHandler.getAdvancementHandler();
        AdvancementEntry root = handler.get(Identifier.of("zombiegolems", "root"));
        if (root == null) {
          LOGGER.error("Zombie Golems root advancement is missing on the client");
          return;
        }
        AdvancementsScreen screen = new AdvancementsScreen(handler);
        client.setScreen(screen);
        screen.selectTab(root);
        LOGGER.info("Opened advancements tab for {}", root.id());
      }
      default -> {}
    }
  }

  private static void hoverUi(MinecraftClient client, Shot shot) {
    if (shot.scene() != Scene.INFECTED_CORE_TOOLTIP) {
      return;
    }
    if (!(client.currentScreen instanceof InventoryScreen screen)) {
      LOGGER.error("Inventory screen is not open for the tooltip shot");
      return;
    }
    Slot target = null;
    for (Slot slot : screen.getScreenHandler().slots) {
      ItemStack stack = slot.getStack();
      if (!stack.isEmpty() && "item.zombiegolems.infected_core".equals(stack.getTranslationKey())) {
        target = slot;
        break;
      }
    }
    if (target == null) {
      LOGGER.error("No Infected Core slot found in the inventory screen");
      return;
    }
    double offsetX = (screen.width - 176) / 2.0;
    double offsetY = (screen.height - 166) / 2.0;
    double scaledX = offsetX + target.x + 8.0;
    double scaledY = offsetY + target.y + 8.0;
    double windowX = scaledX * client.getWindow().getWidth() / screen.width;
    double windowY = scaledY * client.getWindow().getHeight() / screen.height;
    long handle = client.getWindow().getHandle();
    GLFW.glfwFocusWindow(handle);
    GLFW.glfwSetCursorPos(handle, windowX, windowY);
    long x11Window = GLFWNativeX11.glfwGetX11Window(handle);
    try {
      Process process =
          new ProcessBuilder(
                  "xdotool",
                  "mousemove",
                  "--window",
                  Long.toString(x11Window),
                  Integer.toString((int) Math.round(windowX)),
                  Integer.toString((int) Math.round(windowY)))
              .redirectErrorStream(true)
              .redirectOutput(ProcessBuilder.Redirect.DISCARD)
              .start();
      if (!process.waitFor(2, TimeUnit.SECONDS)) {
        process.destroy();
      }
    } catch (Exception exception) {
      LOGGER.warn("Could not move the X11 cursor with xdotool", exception);
    }
    try {
      Field mouseX = client.mouse.getClass().getDeclaredField("x");
      Field mouseY = client.mouse.getClass().getDeclaredField("y");
      mouseX.setAccessible(true);
      mouseY.setAccessible(true);
      mouseX.setDouble(client.mouse, windowX);
      mouseY.setDouble(client.mouse, windowY);
    } catch (ReflectiveOperationException exception) {
      LOGGER.warn("Could not set the mouse position for the tooltip shot", exception);
    }
    LOGGER.info(
        "Hovering Infected Core slot at scaled {},{} window {},{} x11 {}",
        scaledX,
        scaledY,
        windowX,
        windowY,
        x11Window);
  }

  private static int findGround(ServerWorld level) {
    for (int y = 100; y >= level.getBottomY(); y--) {
      BlockState state = level.getBlockState(new BlockPos(0, y, 0));
      if (!state.isAir()) {
        return y;
      }
    }
    return 64;
  }

  /** Teleports the player so the camera eye sits at the first point, looking at the second. */
  private static String look(
      double x, double y, double z, double lookX, double lookY, double lookZ) {
    double dx = lookX - x;
    double dy = lookY - y;
    double dz = lookZ - z;
    double yaw = Math.toDegrees(Math.atan2(-dx, dz));
    double pitch = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    return String.format(
        Locale.ROOT, "tp @a %.2f %.2f %.2f %.2f %.2f", x, y - EYE_HEIGHT, z, yaw, pitch);
  }

  private static void execute(MinecraftServer server, String command) {
    ServerCommandSource source = server.getCommandSource().withLevel(4).withSilent();
    server.getCommandManager().executeWithPrefix(source, command);
  }

  private static void beginScreenshot(MinecraftClient client, String filename) {
    File directory = new File(client.runDirectory, "screenshots");
    if (!directory.isDirectory() && !directory.mkdirs()) {
      LOGGER.error("Could not create screenshot directory {}", directory);
    }
    pendingFile = new File(directory, filename);
    if (pendingFile.exists() && !pendingFile.delete()) {
      LOGGER.warn("Could not delete old screenshot {}", pendingFile);
    }
    pendingName = filename;
    screenshotTicks = 0;
    ScreenshotRecorder.saveScreenshot(
        client.runDirectory, filename, client.getFramebuffer(), message -> {});
  }

  private static boolean screenshotReady() {
    screenshotTicks++;
    if (screenshotTicks > 200) {
      LOGGER.error("Timed out waiting for screenshot {}", pendingName);
      pendingFile = null;
      pendingName = null;
      return true;
    }
    if (screenshotTicks < 5) {
      return false;
    }
    if (pendingFile != null && pendingFile.isFile() && pendingFile.length() > 0) {
      LOGGER.info("Captured {}", pendingName);
      pendingFile = null;
      pendingName = null;
      return true;
    }
    return false;
  }

  private static void fail(MinecraftClient client, String message) {
    LOGGER.error("Capture failed: {}", message);
    state = 4;
    client.scheduleStop();
  }
}
