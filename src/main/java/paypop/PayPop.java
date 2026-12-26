package paypop;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

public class PayPop implements ClientModInitializer {
    private static final Pattern PAID = Pattern.compile(
            "^(\\.?\\w{2,16}) paid you \\$\\h*([\\d.,]+[KMBT]?)\\.?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern GOT = Pattern.compile(
            "^SMP\\h*\\u00BB\\h*You received \\$\\h*([\\d.,]+[KMBT]?) from (\\.?\\w{2,16})\\.?$", Pattern.CASE_INSENSITIVE);
    private static final long DURATION = 3000;

    private static String name = "";
    private static String money = "";
    private static long start = 0;

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String line = message.getString().replaceAll("§.", "").trim();
            Matcher m = PAID.matcher(line);
            if (m.matches()) show(m.group(1), m.group(2));
            Matcher g = GOT.matcher(line);
            if (g.matches()) show(g.group(2), g.group(1));
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("paytest").executes(c -> {
                    show("Steve", "5M");
                    return 1;
                })));

        HudElementRegistry.addLast(Identifier.of("paypop", "popup"), (ctx, tick) -> render(ctx));
    }

    private static void show(String who, String amount) {
        name = who + " paid you";
        money = "$" + amount;
        start = System.currentTimeMillis();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 1f);
    }

    private static void render(DrawContext ctx) {
        long t = System.currentTimeMillis() - start;
        if (t > DURATION) return;
        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 4;

        ItemStack emerald = new ItemStack(Items.EMERALD);
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        float s = t / 1000f;
        for (int i = 0; i < 48; i++) {
            double angle = i * 2.4;
            double speed = 60 + (i % 6) * 25;
            int x = (int) (cx + Math.cos(angle) * speed * s) - 8;
            int y = (int) (cy + Math.sin(angle) * speed * s + 70 * s * s) - 8;
            ctx.drawItem(i % 2 == 0 ? emerald : gold, x, y);
        }

        float p = Math.min(1f, t / 350f) - 1f;
        float scale = 1f + 2.7f * p * p * p + 1.7f * p * p;
        scale *= Math.min(1f, (DURATION - t) / 250f);

        var font = MinecraftClient.getInstance().textRenderer;
        int half = Math.max(font.getWidth(name), font.getWidth(money) * 2) + 14;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx, cy);
        ctx.getMatrices().scale(scale, scale);
        ctx.fill(-half, -26, half, 30, 0xD0101010);
        ctx.fill(-half, -28, half, -26, 0xFFFFD700);
        ctx.fill(-half, 30, half, 32, 0xFFFFD700);
        ctx.getMatrices().scale(2f, 2f);
        ctx.drawCenteredTextWithShadow(font, name, 0, -10, 0xFFFFFFFF);
        ctx.getMatrices().scale(2f, 2f);
        ctx.drawCenteredTextWithShadow(font, money, 0, 1, 0xFF55FF55);
        ctx.getMatrices().popMatrix();
    }
}
