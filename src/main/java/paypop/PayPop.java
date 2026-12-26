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
    // Change this line if your server words the payment message differently.
    // Group 1 = player name, group 2 = amount.
    private static final Pattern PAID = Pattern.compile(
            "^(\\.?\\w{2,16}) paid you \\$([\\d.,]+[KMBT]?)\\.?$", Pattern.CASE_INSENSITIVE);
    private static final long DURATION = 3000;

    private static String text = "";
    private static long start = 0;

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            Matcher m = PAID.matcher(message.getString().replaceAll("§.", "").trim());
            if (m.matches()) show(m.group(1), m.group(2));
        });

        // /paytest shows a fake popup so you can check it works
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("paytest").executes(c -> {
                    show("Steve", "5M");
                    return 1;
                })));

        HudElementRegistry.addLast(Identifier.of("paypop", "popup"), (ctx, tick) -> render(ctx));
    }

    private static void show(String name, String amount) {
        text = name + " paid you $" + amount + "!";
        start = System.currentTimeMillis();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 1f);
    }

    private static void render(DrawContext ctx) {
        long t = System.currentTimeMillis() - start;
        if (t > DURATION) return;
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();

        // raining emeralds and gold
        ItemStack emerald = new ItemStack(Items.EMERALD);
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        for (int i = 0; i < 40; i++) {
            int x = (i * 97) % Math.max(1, w - 16);
            int y = (int) (t * (0.08 + (i % 5) * 0.02)) - 20 - (i * 37) % 120;
            if (y > -16 && y < h) ctx.drawItem(i % 2 == 0 ? emerald : gold, x, y);
        }

        // banner slides down, then back up at the end
        float in = Math.min(1f, t / 300f);
        float out = Math.min(1f, (DURATION - t) / 300f);
        int y = (int) (-30 + 70 * Math.min(in, out));
        var font = MinecraftClient.getInstance().textRenderer;
        int half = font.getWidth(text) + 12;

        ctx.fill(w / 2 - half, y - 8, w / 2 + half, y + 24, 0xC0000000);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(w / 2f, y);
        ctx.getMatrices().scale(2f, 2f);
        ctx.drawCenteredTextWithShadow(font, text, 0, 0, 0xFF55FF55);
        ctx.getMatrices().popMatrix();
    }
}
