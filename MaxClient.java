package com.maxclient.mod;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.ClientRegistry;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

@Mod(modid = MaxClient.MODID, name = MaxClient.NAME, version = MaxClient.VERSION, clientSideOnly = true)
public class MaxClient {
    public static final String MODID = "maxclient";
    public static final String NAME = "MAX CLIENT";
    public static final String VERSION = "1.1.0";

    private final Minecraft mc = Minecraft.getMinecraft();
    private KeyBinding sprintKey;
    private KeyBinding sneakKey;
    private KeyBinding perspectiveKey;
    private KeyBinding zoomKey;
    private boolean sprintEnabled;
    private boolean sneakEnabled;
    private boolean zoomHeld;
    private boolean leftWasDown;
    private boolean rightWasDown;
    private final Deque<Long> leftClicks = new ArrayDeque<Long>();
    private final Deque<Long> rightClicks = new ArrayDeque<Long>();

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        sprintKey = new KeyBinding("key.maxclient.sprint", Keyboard.KEY_P, "key.categories.maxclient");
        sneakKey = new KeyBinding("key.maxclient.sneak", Keyboard.KEY_O, "key.categories.maxclient");
        perspectiveKey = new KeyBinding("key.maxclient.perspective", Keyboard.KEY_V, "key.categories.maxclient");
        zoomKey = new KeyBinding("key.maxclient.zoom", Keyboard.KEY_Z, "key.categories.maxclient");
        ClientRegistry.registerKeyBinding(sprintKey);
        ClientRegistry.registerKeyBinding(sneakKey);
        ClientRegistry.registerKeyBinding(perspectiveKey);
        ClientRegistry.registerKeyBinding(zoomKey);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.theWorld == null) return;

        while (sprintKey.isPressed()) sprintEnabled = !sprintEnabled;
        while (sneakKey.isPressed()) sneakEnabled = !sneakEnabled;
        while (perspectiveKey.isPressed()) mc.gameSettings.thirdPersonView = (mc.gameSettings.thirdPersonView + 1) % 3;
        zoomHeld = zoomKey.isKeyDown();

        if (sprintEnabled && !sneakEnabled && (mc.thePlayer.moveForward != 0.0F || mc.thePlayer.moveStrafing != 0.0F)) {
            mc.thePlayer.setSprinting(true);
        }
        mc.gameSettings.keyBindSneak.pressed = sneakEnabled || Keyboard.isKeyDown(mc.gameSettings.keyBindSneak.getKeyCode());

        long now = System.currentTimeMillis();
        boolean leftDown = Mouse.isButtonDown(0);
        boolean rightDown = Mouse.isButtonDown(1);
        if (leftDown && !leftWasDown) leftClicks.addLast(now);
        if (rightDown && !rightWasDown) rightClicks.addLast(now);
        leftWasDown = leftDown;
        rightWasDown = rightDown;
        trimClicks(leftClicks, now);
        trimClicks(rightClicks, now);
    }

    private void trimClicks(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000L) clicks.removeFirst();
    }

    @SubscribeEvent
    public void onFov(FOVUpdateEvent event) {
        if (zoomHeld) event.newfov = event.fov * 0.25F;
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || mc.thePlayer == null) return;
        ScaledResolution sr = new ScaledResolution(mc);
        int x = 6;
        int y = 6;
        String title = EnumChatFormatting.AQUA + "Aline" + EnumChatFormatting.WHITE + " Client";
        mc.fontRendererObj.drawStringWithShadow(title, x, y, 0xFFFFFF);
        y += 12;
        mc.fontRendererObj.drawStringWithShadow("FPS: " + Minecraft.getDebugFPS(), x, y, 0xFFFFFF);
        y += 11;
        mc.fontRendererObj.drawStringWithShadow("Sprint: " + (sprintEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"), x, y, 0xFFFFFF);

        drawKeystrokes(sr);
        drawCps(sr);
        drawArmor(sr);
    }

    private void drawKeystrokes(ScaledResolution sr) {
        int baseX = 8;
        int baseY = sr.getScaledHeight() - 70;
        drawKey(baseX + 22, baseY, 20, 20, mc.gameSettings.keyBindForward.isKeyDown(), "W");
        drawKey(baseX, baseY + 22, 20, 20, mc.gameSettings.keyBindLeft.isKeyDown(), "A");
        drawKey(baseX + 22, baseY + 22, 20, 20, mc.gameSettings.keyBindBack.isKeyDown(), "S");
        drawKey(baseX + 44, baseY + 22, 20, 20, mc.gameSettings.keyBindRight.isKeyDown(), "D");
        drawKey(baseX, baseY + 44, 64, 14, mc.gameSettings.keyBindJump.isKeyDown(), "JUMP");
    }

    private void drawKey(int x, int y, int w, int h, boolean down, String label) {
        Gui.drawRect(x, y, x + w, y + h, down ? 0xCC20A060 : 0xAA111111);
        mc.fontRendererObj.drawString(label, x + (w - mc.fontRendererObj.getStringWidth(label)) / 2,
                y + (h - mc.fontRendererObj.FONT_HEIGHT) / 2, 0xFFFFFF);
    }

    private void drawCps(ScaledResolution sr) {
        String cps = "CPS: " + leftClicks.size() + " | " + rightClicks.size();
        int x = sr.getScaledWidth() - mc.fontRendererObj.getStringWidth(cps) - 7;
        mc.fontRendererObj.drawStringWithShadow(cps, x, 7, 0xFFFFFF);
    }

    private void drawArmor(ScaledResolution sr) {
        if (mc.thePlayer == null) return;
        int x = sr.getScaledWidth() / 2 - 36;
        int y = sr.getScaledHeight() - 24;
        for (int i = 3; i >= 0; i--) {
            ItemStack stack = mc.thePlayer.inventory.armorInventory[i];
            if (stack != null) {
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
                mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, stack, x, y);
            }
            x += 18;
        }
    }
}
