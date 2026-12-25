package pl.thyron;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Modules {
    private static int ticks, eatSlot = -1, toolSlot = -1, reconnect;
    private static boolean flew, fast, stepped, bright, wasOnGround;
    private static ServerInfo last;

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Modules::tick);
        HudRenderCallback.EVENT.register((ctx, counter) -> overlay(ctx, counter.getTickDelta(false)));
        AttackEntityCallback.EVENT.register((player, world, hand, target, hit) -> {
            var mc = MinecraftClient.getInstance();
            if (world.isClient && mc.isInSingleplayer() && Thyron.on("Criticals") && player.isOnGround()) {
                if (Thyron.num("Criticals.Mode", 0) == 1) player.jump();
                else for (double dy : new double[]{0.0625, 0})
                    mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                            player.getX(), player.getY() + dy, player.getZ(), false, false));
            }
            return ActionResult.PASS;
        });
    }

    private static void tick(MinecraftClient mc) {
        ticks++;
        reconnect(mc);
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) return;
        fullbright(p);
        if (Thyron.on("AutoRespawn") && p.isDead()) p.requestRespawn();
        visuals(mc, p);
        autoTool(mc, p);
        if (Thyron.on("AutoSprint")) {
            var o = mc.options;
            boolean omni = ClickGui.optBool("AutoSprint", "Omni", false) && mc.isInSingleplayer()
                    && (o.backKey.isPressed() || o.leftKey.isPressed() || o.rightKey.isPressed());
            if ((o.forwardKey.isPressed() || omni) && !p.isSneaking()) p.setSprinting(true);
        }
        if (mc.isInSingleplayer()) {
            movement(p);
            if (Thyron.on("No Fall") && p.fallDistance > 2)
                mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, p.horizontalCollision));
        }
        if (mc.currentScreen != null) return;
        autoTotem(mc, p);
        autoArmor(mc, p);
        autoEat(mc, p);
        fastBreak(mc, p);
        if (Thyron.on("Aim Assist")) aim(mc, p);
        if (Thyron.on("Aura") && p.getAttackCooldownProgress(0) >= 1) {
            LivingEntity t = nearest(mc, p, ClickGui.optNum("Aura", "Range", 3f), ClickGui.optBool("Aura", "Teams", false));
            if (t != null) {
                mc.interactionManager.attackEntity(p, t);
                p.swingHand(Hand.MAIN_HAND);
            }
        }
    }

    private static void fastBreak(MinecraftClient mc, ClientPlayerEntity p) {
        if (Thyron.on("FastBreak") && mc.options.useKey.isPressed()
                && ticks % ((int) ClickGui.optNum("FastBreak", "Delay", 1f) + 1) == 0
                && p.getMainHandStack().getItem() instanceof BlockItem
                && mc.crosshairTarget instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK)
            mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, b);
    }

    private static void movement(ClientPlayerEntity p) {
        var a = p.getAbilities();
        if (Thyron.on("Fly")) {
            if (Thyron.num("Fly.Mode", 0) == 0) {
                a.allowFlying = true;
                a.flying = true;
                flew = true;
            } else if (!p.isOnGround() && p.getVelocity().y < -0.05) {
                p.setVelocity(p.getVelocity().x, -0.05, p.getVelocity().z);
            }
        } else if (flew) {
            a.allowFlying = p.isCreative() || p.isSpectator();
            a.flying = a.flying && a.allowFlying;
            flew = false;
        }
        var speed = p.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (Thyron.on("Speed")) {
            speed.setBaseValue(0.1 * (1 + 0.5 * (ClickGui.optNum("Speed", "Value", 1f) - 1)));
            fast = true;
        } else if (fast) {
            speed.setBaseValue(0.1);
            fast = false;
        }
        var step = p.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        if (Thyron.on("Step")) {
            step.setBaseValue(Thyron.num("Step.Height", 1));
            stepped = true;
        } else if (stepped) {
            step.setBaseValue(0.6);
            stepped = false;
        }
    }

    private static void fullbright(ClientPlayerEntity p) {
        if (Thyron.on("FullBright")) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false));
            bright = true;
        } else if (bright) {
            p.removeStatusEffect(StatusEffects.NIGHT_VISION);
            bright = false;
        }
    }

    private static void autoTool(MinecraftClient mc, ClientPlayerEntity p) {
        var inv = p.getInventory();
        boolean legit = Thyron.on("LegitHelper") && ClickGui.optBool("LegitHelper", "Auto Tool", true);
        if ((Thyron.on("AutoTool") || legit) && mc.options.attackKey.isPressed()
                && mc.crosshairTarget instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) {
            var state = mc.world.getBlockState(b.getBlockPos());
            int best = inv.selectedSlot;
            for (int i = 0; i < 9; i++)
                if (inv.getStack(i).getMiningSpeedMultiplier(state) > inv.getStack(best).getMiningSpeedMultiplier(state)) best = i;
            if (best != inv.selectedSlot) {
                if (toolSlot < 0) toolSlot = inv.selectedSlot;
                inv.selectedSlot = best;
            }
        } else if (toolSlot >= 0 && !mc.options.attackKey.isPressed()) {
            if (ClickGui.optBool("AutoTool", "Swap Back", true)) inv.selectedSlot = toolSlot;
            toolSlot = -1;
        }
    }

    private static void autoTotem(MinecraftClient mc, ClientPlayerEntity p) {
        if (!Thyron.on("AutoTotem") || p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)
                || ticks % ((int) ClickGui.optNum("AutoTotem", "Delay", 1f) + 1) != 0) return;
        for (int i = 0; i < 36; i++)
            if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, i < 9 ? 36 + i : i, 40, SlotActionType.SWAP, p);
                return;
            }
    }

    private static void autoArmor(MinecraftClient mc, ClientPlayerEntity p) {
        if (!Thyron.on("AutoArmor") || ticks % ((int) ClickGui.optNum("AutoArmor", "Delay", 2f) + 1) != 0) return;
        for (int i = 0; i < 36; i++) {
            var eq = p.getInventory().getStack(i).get(DataComponentTypes.EQUIPPABLE);
            if (eq == null || eq.slot().getType() != EquipmentSlot.Type.HUMANOID_ARMOR
                    || !p.getEquippedStack(eq.slot()).isEmpty()) continue;
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, i < 9 ? 36 + i : i, 0, SlotActionType.QUICK_MOVE, p);
            return;
        }
    }

    // efekty widoczne tylko u gracza
    private static void visuals(MinecraftClient mc, ClientPlayerEntity p) {
        if (Thyron.on("WorldTime")) {
            int mode = Thyron.num("WorldTime.Mode", 0);
            long time = mode == 0 ? 6000 : mode == 1 ? 18000 : (long) ClickGui.optNum("WorldTime", "Time", 6000f);
            mc.world.getLevelProperties().setTimeOfDay(time);
        }
        if (Thyron.on("Trails") && p.getVelocity().horizontalLengthSquared() > 0.005)
            mc.world.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
        boolean ground = p.isOnGround();
        if (Thyron.on("JumpCircle") && wasOnGround && !ground && p.getVelocity().y > 0) {
            float r = ClickGui.optNum("JumpCircle", "Radius", 2f);
            for (int i = 0; i < 40; i++) {
                double a = Math.PI * 2 * i / 40;
                mc.world.addParticle(ParticleTypes.END_ROD,
                        p.getX() + Math.cos(a) * r, p.getY() + 0.05, p.getZ() + Math.sin(a) * r, 0, 0, 0);
            }
        }
        wasOnGround = ground;
    }

    private static void hud(DrawContext ctx, MinecraftClient mc) {
        if (!Thyron.on("HUD")) return;
        var font = mc.textRenderer;
        int color = ClickGui.hudColor(), y = 4;
        if (ClickGui.optBool("HUD", "Watermark", true)) {
            ctx.drawTextWithShadow(font, "Thyron", 4, y, color);
            y += 11;
        }
        if (ClickGui.optBool("HUD", "FPS", false)) {
            ctx.drawTextWithShadow(font, mc.getCurrentFps() + " FPS", 4, y, 0xFFFFFFFF);
            y += 11;
        }
        if (ClickGui.optBool("HUD", "Coords", true))
            ctx.drawTextWithShadow(font, "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " "
                    + mc.player.getBlockZ(), 4, ctx.getScaledWindowHeight() - 12, 0xFFFFFFFF);
        if (ClickGui.optBool("HUD", "ArrayList", true)) {
            var names = java.util.Arrays.stream(ClickGui.MODS).map(m -> m[0]).filter(Thyron::on)
                    .sorted(java.util.Comparator.comparingInt((String n) -> font.getWidth(n)).reversed()).toList();
            int row = 4;
            for (String n : names) {
                ctx.drawTextWithShadow(font, n, ctx.getScaledWindowWidth() - font.getWidth(n) - 4, row, color);
                row += 11;
            }
        }
    }

    private static void autoEat(MinecraftClient mc, ClientPlayerEntity p) {
        var inv = p.getInventory();
        boolean auto = Thyron.on("Auto Eat")
                || (Thyron.on("LegitHelper") && ClickGui.optBool("LegitHelper", "Auto Eat", true));
        boolean hungry = auto && p.getHungerManager().getFoodLevel() <= Math.min(19, (int) ClickGui.optNum("Auto Eat", "Hunger", 14f));
        if (hungry) {
            for (int i = 0; i < 9; i++)
                if (inv.getStack(i).contains(DataComponentTypes.FOOD)) {
                    if (eatSlot < 0) eatSlot = inv.selectedSlot;
                    inv.selectedSlot = i;
                    mc.options.useKey.setPressed(true);
                    return;
                }
        }
        if (eatSlot >= 0) {
            mc.options.useKey.setPressed(false);
            inv.selectedSlot = eatSlot;
            eatSlot = -1;
        }
    }

    private static void reconnect(MinecraftClient mc) {
        if (mc.getCurrentServerEntry() != null) last = mc.getCurrentServerEntry();
        if (!Thyron.on("Auto Reconnect") || last == null || !(mc.currentScreen instanceof DisconnectedScreen)) {
            reconnect = 0;
        } else if (++reconnect >= 20 * Thyron.num("Auto Reconnect.Delay", 5)) {
            reconnect = 0;
            ConnectScreen.connect(new TitleScreen(), mc, ServerAddress.parse(last.address), last, false, null);
        }
    }

    private static LivingEntity nearest(MinecraftClient mc, ClientPlayerEntity p, double range, boolean teams) {
        LivingEntity best = null;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity l) || l == p || !l.isAlive() || l instanceof ArmorStandEntity) continue;
            if (teams && p.isTeammate(l)) continue;
            double d = p.distanceTo(l);
            if (d <= range && p.canSee(l)) { best = l; range = d; }
        }
        return best;
    }

    private static void aim(MinecraftClient mc, ClientPlayerEntity p) {
        if (Thyron.num("Aim Assist.Checks", 0) == 0 && mc.options.attackKey.isPressed()
                && mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.BLOCK) return;
        LivingEntity t = nearest(mc, p, 5, Thyron.on("Aim Assist.Teams"));
        if (t == null) return;
        Vec3d d = t.getBoundingBox().getCenter().subtract(p.getEyePos());
        float yaw = MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90 - p.getYaw());
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))) - p.getPitch();
        if (Math.abs(yaw) > 60) return;
        boolean smooth = Thyron.num("Aim Assist.Interpolation", 0) == 1;
        p.setYaw(p.getYaw() + (smooth ? yaw * 0.2f : MathHelper.clamp(yaw, -4, 4)));
        p.setPitch(p.getPitch() + (smooth ? pitch * 0.2f : MathHelper.clamp(pitch, -4, 4)));
    }

    // pozycja w swiecie -> piksele ekranu; null, gdy punkt jest za kamera
    private static int[] project(MinecraftClient mc, Vec3d pos) {
        var cam = mc.gameRenderer.getCamera();
        Vector3f v = pos.subtract(cam.getPos()).toVector3f().rotate(new Quaternionf(cam.getRotation()).conjugate());
        if (v.z > -0.1f) return null;
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        double f = h / 2.0 / Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2);
        return new int[]{(int) (w / 2.0 + v.x / -v.z * f), (int) (h / 2.0 - v.y / -v.z * f)};
    }

    private static void overlay(DrawContext ctx, float delta) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden || mc.currentScreen != null) return;
        hud(ctx, mc);
        boolean esp = Thyron.on("ESP"), tracers = Thyron.on("Tracers"), tags = Thyron.on("NameTags");
        if (!esp && !tracers && !tags) return;
        int color = ClickGui.hudColor(), sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity l) || l == mc.player || l instanceof ArmorStandEntity) continue;
            boolean player = l instanceof PlayerEntity;
            Vec3d base = l.getLerpedPos(delta);
            int[] feet = project(mc, base), head = project(mc, base.add(0, l.getHeight(), 0));
            if (feet == null || head == null) continue;
            boolean showEsp = esp && (player ? ClickGui.optBool("ESP", "Players", true) : ClickGui.optBool("ESP", "Mobs", true));
            if (showEsp) {
                int half = Math.max(2, Math.abs(feet[1] - head[1]) / 4);
                ctx.drawBorder(head[0] - half, head[1], half * 2, Math.max(2, feet[1] - head[1]), color);
            }
            boolean showTracer = tracers && (player ? ClickGui.optBool("Tracers", "Players", true) : ClickGui.optBool("Tracers", "Mobs", true));
            if (showTracer) {
                int width = (int) ClickGui.optNum("Tracers", "Width", 1f);
                int tx = MathHelper.clamp(feet[0], 0, sw), ty = MathHelper.clamp(feet[1], 0, sh);
                int steps = Math.max(1, Math.max(Math.abs(tx - sw / 2), Math.abs(ty - sh / 2)));
                for (int i = 0; i <= steps; i++) {
                    int x = sw / 2 + (tx - sw / 2) * i / steps, y = sh / 2 + (ty - sh / 2) * i / steps;
                    ctx.fill(x, y, x + width, y + width, color);
                }
            }
            if (tags) {
                String s = l.getName().getString();
                if (ClickGui.optBool("NameTags", "Health", true)) s += " " + Math.round(l.getHealth()) + " HP";
                if (ClickGui.optBool("NameTags", "Armor", false)) s += " [" + l.getArmor() + "]";
                ctx.drawCenteredTextWithShadow(mc.textRenderer, s, head[0], head[1] - 11, 0xFFFFFFFF);
            }
        }
    }
}
