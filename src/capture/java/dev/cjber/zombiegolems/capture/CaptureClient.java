package dev.cjber.zombiegolems.capture;

import dev.cjber.zombiegolems.server.GolemSpawner;
import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.block.BlockState;
import net.minecraft.block.PlantBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientAdvancementManager;
import net.minecraft.client.tutorial.TutorialStep;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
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
  private static final int SCAN_RADIUS = 48;
  private static final int GRID = SCAN_RADIUS * 2 + 1;
  private static final double SUBJECT_DISTANCE = 5.6;
  private static final int VILLAGE_WAIT_TICKS = 100;
  private static final Pattern LOCATION = Pattern.compile("\\[(-?\\d+), (~|-?\\d+), (-?\\d+)\\]");

  private enum Scene {
    ZOMBIE_GOLEM,
    IRON_GOLEM_DUEL,
    INFECTED_CORE_TOOLTIP,
    ADVANCEMENTS,
    GOLEM_RISING,
    GOLEM_CURING,
    CORE_DROP
  }

  private record Shot(
      String name, Scene scene, boolean ui, boolean showHud, int settleTicks, int captureTicks) {}

  private record View(
      double camX,
      double camZ,
      int camGround,
      double forwardX,
      double forwardZ,
      double yaw,
      int score) {}

  private record Feedback() implements CommandOutput {
    private static final StringBuilder TEXT = new StringBuilder();

    private static void clear() {
      TEXT.setLength(0);
    }

    private static String text() {
      return TEXT.toString();
    }

    @Override
    public void sendMessage(Text message) {
      TEXT.append(message.getString());
    }

    @Override
    public boolean shouldReceiveFeedback() {
      return true;
    }

    @Override
    public boolean shouldTrackOutput() {
      return true;
    }

    @Override
    public boolean shouldBroadcastConsoleToOps() {
      return false;
    }
  }

  private static final List<Shot> SHOTS =
      List.of(
          new Shot("zombie-golem", Scene.ZOMBIE_GOLEM, false, false, 70, 30),
          new Shot("iron-golem-vs-zombie-golem", Scene.IRON_GOLEM_DUEL, false, false, 70, 30),
          new Shot("infected-core-tooltip", Scene.INFECTED_CORE_TOOLTIP, true, false, 60, 40),
          new Shot("advancements", Scene.ADVANCEMENTS, true, false, 80, 40),
          new Shot("golem-rising", Scene.GOLEM_RISING, false, false, 70, 6),
          new Shot("golem-curing", Scene.GOLEM_CURING, false, false, 70, 30),
          new Shot("infected-core-drop", Scene.CORE_DROP, false, false, 70, 30));

  private static boolean enabled;
  private static int state;
  private static int ticks;
  private static int shotIndex;
  private static int stage;
  private static boolean villageLocated;
  private static boolean villageReady;
  private static boolean serverStarted;
  private static volatile boolean serverDone;
  private static volatile boolean serverResult;
  private static int villageX;
  private static int villageZ;
  private static final int[] GROUND = new int[GRID * GRID];
  private static final boolean[] OPEN = new boolean[GRID * GRID];
  private static final boolean[] HOUSE = new boolean[GRID * GRID];
  private static final List<View> VIEWS = new ArrayList<>();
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
    if (ticks > 14000) {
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
                new GeneratorOptions(WORLD_SEED, true, false),
                CaptureClient::defaultDimensions,
                null);
      } catch (RuntimeException exception) {
        fail(client, "Could not create the capture world: " + exception);
      }
      state = 1;
      ticks = 0;
    }
  }

  private static net.minecraft.world.dimension.DimensionOptionsRegistryHolder defaultDimensions(
      DynamicRegistryManager registries) {
    Registry<WorldPreset> presets = registries.get(RegistryKeys.WORLD_PRESET);
    return presets.getOrThrow(WorldPresets.DEFAULT).createDimensionsRegistryHolder();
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
        if (!villageLocated) {
          if (!serverStarted) {
            if (ticks < 10) {
              return;
            }
            serverStarted = true;
            serverDone = false;
            server.execute(() -> {
              serverResult = locateVillageNow(server);
              serverDone = true;
            });
            return;
          }
          if (!serverDone) {
            return;
          }
          villageLocated = serverResult;
          serverStarted = false;
          ticks = 0;
          if (!villageLocated) {
            fail(client, "Could not locate a plains or taiga village");
          }
          return;
        }
        if (!villageReady) {
          if (!serverStarted) {
            if (ticks < VILLAGE_WAIT_TICKS) {
              return;
            }
            serverStarted = true;
            serverDone = false;
            server.execute(() -> {
              serverResult = prepareVillageNow(server);
              serverDone = true;
            });
            return;
          }
          if (!serverDone) {
            return;
          }
          villageReady = serverResult;
          serverStarted = false;
          ticks = 0;
          if (!villageReady) {
            fail(client, "No usable natural village scene");
          }
          return;
        }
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

  private static boolean locateVillageNow(IntegratedServer server) {
    boolean found = false;
    for (String structure : new String[] {"minecraft:village_plains", "minecraft:village_taiga"}) {
      Matcher matcher = LOCATION.matcher(locate(server, structure));
      if (matcher.find()) {
        villageX = Integer.parseInt(matcher.group(1));
        villageZ = Integer.parseInt(matcher.group(3));
        found = true;
        LOGGER.info("Found {} at [{}, {}]", structure, villageX, villageZ);
        break;
      }
    }
    if (found) {
      execute(server, "gamemode spectator @a");
      execute(server, "time set 6000");
      execute(server, "weather clear");
      execute(
          server,
          String.format(Locale.ROOT, "tp @a %.2f 120 %.2f", villageX + 0.5, villageZ + 0.5));
    }
    return found;
  }

  private static String locate(IntegratedServer server, String structure) {
    Feedback.clear();
    ServerCommandSource source = server.getCommandSource().withLevel(4).withOutput(new Feedback());
    server.getCommandManager().executeWithPrefix(source, "locate structure " + structure);
    String text = Feedback.text();
    LOGGER.info("Locate {} -> {}", structure, text);
    return text;
  }

  private static boolean prepareVillageNow(IntegratedServer server) {
    ServerWorld world = server.getOverworld();
    scanVillage(world);
    if (VIEWS.isEmpty()) {
      LOGGER.error("No open village ground found near [{}, {}]", villageX, villageZ);
      return false;
    }
    StringBuilder selected = new StringBuilder();
    for (View view : VIEWS) {
      selected.append(
          String.format(
              Locale.ROOT,
              " [cam %.1f %.1f y%d yaw %.1f score %d]",
              view.camX(),
              view.camZ(),
              view.camGround(),
              view.yaw(),
              view.score()));
    }
    LOGGER.info("Selected village views:{}", selected);
    return true;
  }

  private static void scanVillage(ServerWorld world) {
    for (int lz = -SCAN_RADIUS; lz <= SCAN_RADIUS; lz++) {
      for (int lx = -SCAN_RADIUS; lx <= SCAN_RADIUS; lx++) {
        int wx = villageX + lx;
        int wz = villageZ + lz;
        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx, wz);
        BlockState below = world.getBlockState(new BlockPos(wx, top - 1, wz));
        int idx = index(lx, lz);
        GROUND[idx] = top;
        OPEN[idx] = isGround(below) && isClearColumn(world, wx, top, wz);
        boolean house = false;
        for (int y = top - 1; y >= top - 18; y--) {
          if (isHouseBlock(world.getBlockState(new BlockPos(wx, y, wz)))) {
            house = true;
            break;
          }
        }
        HOUSE[idx] = house;
      }
    }

    List<View> found = new ArrayList<>();
    for (int lx = -30; lx <= 30; lx++) {
      for (int lz = -30; lz <= 30; lz++) {
        int idx = index(lx, lz);
        if (!OPEN[idx]) {
          continue;
        }
        int camGround = GROUND[idx];
        for (int step = 0; step < 16; step++) {
          double yaw = step * 22.5;
          double forwardX = -Math.sin(Math.toRadians(yaw));
          double forwardZ = Math.cos(Math.toRadians(yaw));
          double camX = villageX + lx + 0.5;
          double camZ = villageZ + lz + 0.5;
          double subjectX = camX + forwardX * SUBJECT_DISTANCE;
          double subjectZ = camZ + forwardZ * SUBJECT_DISTANCE;
          int sx = MathHelper.floor(subjectX);
          int sz = MathHelper.floor(subjectZ);
          int sidx = gridIndex(sx, sz);
          if (sidx < 0 || !OPEN[sidx]) {
            continue;
          }
          int subjectGround = GROUND[sidx];
          if (subjectGround != camGround) {
            continue;
          }
          if (!openFootprint(sx, sz, subjectGround, 3)) {
            continue;
          }
          if (!openFootprint(villageX + lx, villageZ + lz, camGround, 2)) {
            continue;
          }
          boolean lineClear = true;
          for (int t = 1; t < SUBJECT_DISTANCE; t++) {
            int px = MathHelper.floor(camX + forwardX * t);
            int pz = MathHelper.floor(camZ + forwardZ * t);
            int pidx = gridIndex(px, pz);
            if (pidx < 0 || !OPEN[pidx] || GROUND[pidx] != camGround) {
              lineClear = false;
              break;
            }
          }
          if (!lineClear) {
            continue;
          }
          int score = backgroundScore(camX, camZ, forwardX, forwardZ);
          if (score >= 2) {
            found.add(new View(camX, camZ, camGround, forwardX, forwardZ, yaw, score));
          }
        }
      }
    }
    found.sort(Comparator.comparingInt(View::score).reversed());
    VIEWS.clear();
    for (View candidate : found) {
      boolean distinct = true;
      for (View chosen : VIEWS) {
        double dx = candidate.camX() - chosen.camX();
        double dz = candidate.camZ() - chosen.camZ();
        if (dx * dx + dz * dz < 12.0 * 12.0) {
          distinct = false;
          break;
        }
      }
      if (distinct) {
        VIEWS.add(candidate);
        if (VIEWS.size() == 3) {
          break;
        }
      }
    }
    if (VIEWS.isEmpty() && !found.isEmpty()) {
      VIEWS.add(found.get(0));
    }
    while (VIEWS.size() < 3 && !VIEWS.isEmpty()) {
      View first = VIEWS.get(0);
      VIEWS.add(
          new View(
              first.camX(),
              first.camZ(),
              first.camGround(),
              first.forwardX(),
              first.forwardZ(),
              first.yaw(),
              first.score()));
    }
  }

  private static boolean openFootprint(int centerX, int centerZ, int ground, int radius) {
    for (int ox = -radius; ox <= radius; ox++) {
      for (int oz = -radius; oz <= radius; oz++) {
        int idx = gridIndex(centerX + ox, centerZ + oz);
        if (idx < 0 || !OPEN[idx] || GROUND[idx] != ground) {
          return false;
        }
      }
    }
    return true;
  }

  private static int backgroundScore(double camX, double camZ, double forwardX, double forwardZ) {
    double rightX = -forwardZ;
    double rightZ = forwardX;
    int score = 0;
    for (int distance = 9; distance <= 23; distance += 2) {
      for (int lateral = -10; lateral <= 10; lateral += 2) {
        int x = MathHelper.floor(camX + forwardX * distance + rightX * lateral);
        int z = MathHelper.floor(camZ + forwardZ * distance + rightZ * lateral);
        int idx = gridIndex(x, z);
        if (idx >= 0 && HOUSE[idx]) {
          score++;
        }
      }
    }
    return score;
  }

  private static int index(int lx, int lz) {
    return (lx + SCAN_RADIUS) + (lz + SCAN_RADIUS) * GRID;
  }

  private static int gridIndex(int worldX, int worldZ) {
    int lx = worldX - villageX;
    int lz = worldZ - villageZ;
    if (lx < -SCAN_RADIUS || lx > SCAN_RADIUS || lz < -SCAN_RADIUS || lz > SCAN_RADIUS) {
      return -1;
    }
    return index(lx, lz);
  }

  private static boolean isGround(BlockState state) {
    String path = Registries.BLOCK.getId(state.getBlock()).getPath();
    return path.equals("grass_block")
        || path.equals("dirt")
        || path.equals("dirt_path")
        || path.equals("coarse_dirt")
        || path.equals("podzol")
        || path.equals("rooted_dirt")
        || path.equals("farmland")
        || path.equals("gravel")
        || path.equals("sand");
  }

  private static boolean isHouseBlock(BlockState state) {
    String path = Registries.BLOCK.getId(state.getBlock()).getPath();
    return path.contains("planks")
        || path.contains("cobblestone")
        || path.contains("stone_bricks")
        || path.contains("glass")
        || path.contains("door")
        || path.contains("stairs")
        || path.contains("slab")
        || path.contains("bricks")
        || path.contains("terracotta")
        || path.contains("stripped");
  }

  private static boolean isClearColumn(ServerWorld world, int x, int top, int z) {
    for (int y = top; y <= top + 3; y++) {
      BlockPos pos = new BlockPos(x, y, z);
      BlockState state = world.getBlockState(pos);
      if (!state.isAir() && !(state.getBlock() instanceof PlantBlock)) {
        return false;
      }
      if (!world.getFluidState(pos).isEmpty()) {
        return false;
      }
    }
    return true;
  }

  private static int surfaceY(ServerWorld world, double x, double z) {
    return world.getTopY(
        Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MathHelper.floor(x), MathHelper.floor(z));
  }

  private static void runSetup(MinecraftClient client, IntegratedServer server, Shot shot) {
    server.executeSync(() -> {
      ServerWorld world = server.getOverworld();
      for (String command :
          new String[] {
            "gamerule doDaylightCycle false",
            "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false",
            "gamerule randomTickSpeed 0",
            "gamerule announceAdvancements false",
            "gamerule doFireTick false",
            "weather clear",
            "kill @e[tag=zg_capture]",
            "kill @e[type=minecraft:item]",
            "kill @e[type=minecraft:experience_orb]",
            "kill @e[type=minecraft:villager]",
            "kill @e[type=minecraft:zombie_villager]",
            "kill @e[type=minecraft:iron_golem]",
            "kill @e[type=zombiegolems:zombie_golem]",
            "kill @e[type=minecraft:cat]",
            "difficulty normal"
          }) {
        execute(server, command);
      }
      switch (shot.scene()) {
        case ZOMBIE_GOLEM -> {
          execute(server, "time set 13000");
          setupZombieGolem(server, world, VIEWS.get(0));
        }
        case IRON_GOLEM_DUEL -> {
          execute(server, "time set 6000");
          setupIronGolemDuel(server, world, VIEWS.get(1));
        }
        case INFECTED_CORE_TOOLTIP -> {
          execute(server, "time set 6000");
          execute(server, "gamemode survival @a");
          execute(server, "difficulty peaceful");
          setupTooltip(server);
        }
        case ADVANCEMENTS -> {
          execute(server, "time set 6000");
          execute(server, "gamemode survival @a");
          execute(server, "difficulty peaceful");
          setupAdvancements(server);
        }
        case GOLEM_RISING -> {
          execute(server, "time set 13000");
          setupRising(server, world, VIEWS.get(1));
        }
        case GOLEM_CURING -> {
          execute(server, "time set 6000");
          setupCuring(server, world, VIEWS.get(0));
        }
        case CORE_DROP -> {
          execute(server, "time set 6000");
          setupCoreDrop(server, world, VIEWS.get(2));
        }
      }
    });
    LOGGER.info("Set up scene for {}", shot.name());
  }

  private static void setupZombieGolem(IntegratedServer server, ServerWorld world, View view) {
    double subjectX = view.camX() + view.forwardX() * SUBJECT_DISTANCE;
    double subjectZ = view.camZ() + view.forwardZ() * SUBJECT_DISTANCE;
    double rightX = -view.forwardZ();
    double rightZ = view.forwardX();
    int golemY = surfaceY(world, subjectX, subjectZ);
    float golemYaw = (float) yawTo(subjectX, subjectZ, view.camX(), view.camZ());
    summon(server, "zombiegolems:zombie_golem", subjectX, golemY, subjectZ, golemYaw);
    double[][] villagers = {
      {-2.15, -0.45, -8.0},
      {-1.25, 0.45, 12.0},
      {1.25, 0.45, -12.0},
      {2.15, -0.45, 8.0}
    };
    for (double[] offset : villagers) {
      double x = subjectX + rightX * offset[0] + view.forwardX() * offset[1];
      double z = subjectZ + rightZ * offset[0] + view.forwardZ() * offset[1];
      int y = surfaceY(world, x, z);
      float yaw = (float) (yawTo(x, z, view.camX(), view.camZ()) + offset[2]);
      summon(server, "minecraft:zombie_villager", x, y, z, yaw);
    }
  }

  private static void setupIronGolemDuel(IntegratedServer server, ServerWorld world, View view) {
    double subjectX = view.camX() + view.forwardX() * SUBJECT_DISTANCE;
    double subjectZ = view.camZ() + view.forwardZ() * SUBJECT_DISTANCE;
    double rightX = -view.forwardZ();
    double rightZ = view.forwardX();
    double ironX = subjectX - rightX * 1.7;
    double ironZ = subjectZ - rightZ * 1.7;
    double zombieX = subjectX + rightX * 1.7;
    double zombieZ = subjectZ + rightZ * 1.7;
    int ironY = surfaceY(world, ironX, ironZ);
    int zombieY = surfaceY(world, zombieX, zombieZ);
    double ironDirX = rightX * 0.95 - view.forwardX() * 0.55;
    double ironDirZ = rightZ * 0.95 - view.forwardZ() * 0.55;
    double zombieDirX = -rightX * 0.95 - view.forwardX() * 0.55;
    double zombieDirZ = -rightZ * 0.95 - view.forwardZ() * 0.55;
    float ironYaw = (float) Math.toDegrees(Math.atan2(-ironDirX, ironDirZ));
    float zombieYaw = (float) Math.toDegrees(Math.atan2(-zombieDirX, zombieDirZ));
    summon(server, "minecraft:iron_golem", ironX, ironY, ironZ, ironYaw);
    summon(server, "zombiegolems:zombie_golem", zombieX, zombieY, zombieZ, zombieYaw);
  }

  private static void summon(
      IntegratedServer server, String entity, double x, int y, double z, float yaw) {
    summon(server, entity, x, y, z, yaw, "");
  }

  private static void summon(
      IntegratedServer server,
      String entity,
      double x,
      int y,
      double z,
      float yaw,
      String extraNbt) {
    execute(
        server,
        String.format(
            Locale.ROOT,
            "summon %s %.2f %d %.2f {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Silent:1b,Tags:[\"zg_capture\"],Rotation:[%.1ff,0f]%s}",
            entity,
            x,
            y,
            z,
            yaw,
            extraNbt));
  }

  /** Zombie villagers stand ready; the golem itself rises when the shot is framed. */
  private static void setupRising(IntegratedServer server, ServerWorld world, View view) {
    double subjectX = view.camX() + view.forwardX() * SUBJECT_DISTANCE;
    double subjectZ = view.camZ() + view.forwardZ() * SUBJECT_DISTANCE;
    double rightX = -view.forwardZ();
    double rightZ = view.forwardX();
    double[][] villagers = {
      {-2.4, 0.9, -10.0}, {2.4, 0.9, 10.0}, {-1.3, -0.8, 20.0}, {1.3, -0.8, -20.0}
    };
    for (double[] offset : villagers) {
      double x = subjectX + rightX * offset[0] + view.forwardX() * offset[1];
      double z = subjectZ + rightZ * offset[0] + view.forwardZ() * offset[1];
      float yaw = (float) (yawTo(x, z, subjectX, subjectZ) + offset[2]);
      summon(server, "minecraft:zombie_villager", x, surfaceY(world, x, z), z, yaw);
    }
  }

  private static void setupCuring(IntegratedServer server, ServerWorld world, View view) {
    double subjectX = view.camX() + view.forwardX() * SUBJECT_DISTANCE;
    double subjectZ = view.camZ() + view.forwardZ() * SUBJECT_DISTANCE;
    float yaw = (float) yawTo(subjectX, subjectZ, view.camX(), view.camZ());
    summon(
        server,
        "zombiegolems:zombie_golem",
        subjectX,
        surfaceY(world, subjectX, subjectZ),
        subjectZ,
        yaw,
        ",CureTicks:3000,active_effects:[{id:\"minecraft:strength\",duration:3000,show_particles:1b}]");
  }

  private static void setupCoreDrop(IntegratedServer server, ServerWorld world, View view) {
    double subjectX = view.camX() + view.forwardX() * SUBJECT_DISTANCE;
    double subjectZ = view.camZ() + view.forwardZ() * SUBJECT_DISTANCE;
    float yaw = (float) yawTo(subjectX, subjectZ, view.camX(), view.camZ());
    summon(
        server,
        "zombiegolems:zombie_golem",
        subjectX,
        surfaceY(world, subjectX, subjectZ),
        subjectZ,
        yaw);
  }

  private static double yawTo(double fromX, double fromZ, double toX, double toZ) {
    return Math.toDegrees(Math.atan2(-(toX - fromX), toZ - fromZ));
  }

  private static void setupTooltip(IntegratedServer server) {
    execute(server, "clear @a");
    execute(server, "effect clear @a");
    execute(server, "give @a zombiegolems:infected_core 1");
  }

  private static void setupAdvancements(IntegratedServer server) {
    execute(server, "clear @a");
    execute(server, "effect clear @a");
    execute(server, "advancement revoke @a only zombiegolems:infected_core");
    execute(server, "advancement revoke @a only zombiegolems:root");
    execute(server, "advancement grant @a only zombiegolems:root");
    execute(server, "advancement grant @a only zombiegolems:infected_core");
  }

  private static void frameShot(MinecraftClient client, IntegratedServer server, Shot shot) {
    View view =
        switch (shot.scene()) {
          case ZOMBIE_GOLEM -> VIEWS.get(0);
          case IRON_GOLEM_DUEL -> VIEWS.get(1);
          case INFECTED_CORE_TOOLTIP, ADVANCEMENTS, CORE_DROP -> VIEWS.get(2);
          case GOLEM_RISING -> VIEWS.get(1);
          case GOLEM_CURING -> VIEWS.get(0);
        };
    server.executeSync(() -> {
      ServerWorld world = server.getOverworld();
      double subjectX = view.camX() + view.forwardX() * SUBJECT_DISTANCE;
      double subjectZ = view.camZ() + view.forwardZ() * SUBJECT_DISTANCE;
      int subjectGround = surfaceY(world, subjectX, subjectZ);
      if (shot.ui()) {
        double lookX = view.camX() + view.forwardX() * 12.0;
        double lookZ = view.camZ() + view.forwardZ() * 12.0;
        int lookGround = surfaceY(world, lookX, lookZ);
        execute(
            server,
            look(
                view.camX(),
                view.camGround() + EYE_HEIGHT,
                view.camZ(),
                lookX,
                Math.max(view.camGround(), lookGround) + 1.4,
                lookZ));
      } else if (shot.scene() == Scene.CORE_DROP) {
        // Close and low so the dropped items are readable; the golem dies in front of the lens.
        double camX = subjectX - view.forwardX() * 3.4;
        double camZ = subjectZ - view.forwardZ() * 3.4;
        execute(
            server, look(camX, subjectGround + 1.5, camZ, subjectX, subjectGround + 0.9, subjectZ));
        execute(server, "kill @e[tag=zg_capture,type=zombiegolems:zombie_golem]");
      } else {
        execute(
            server,
            look(
                view.camX(),
                view.camGround() + 1.85,
                view.camZ(),
                subjectX,
                subjectGround + 1.35,
                subjectZ));
        if (shot.scene() == Scene.GOLEM_RISING) {
          float yaw = (float) yawTo(subjectX, subjectZ, view.camX(), view.camZ());
          summon(server, "zombiegolems:zombie_golem", subjectX, subjectGround, subjectZ, yaw);
          GolemSpawner.announceRising(
              world,
              new BlockPos(MathHelper.floor(subjectX), subjectGround, MathHelper.floor(subjectZ)));
        }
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
