package com.thehollow.client.hud;

import com.thehollow.TheHollowMod;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix3x2fStack;

/**
 * The Hollow quest HUD (client only).
 *
 * <p>Life of a quest on screen:
 * <ol>
 *   <li>Fades in as big text in the middle of the screen.</li>
 *   <li>Stays there for {@link #CENTER_HOLD_MS} (10 seconds).</li>
 *   <li>Shrinks and slides to the top right corner ({@link #MOVE_MS}).</li>
 *   <li>Stays in the corner as a small quest until it is completed or replaced.</li>
 * </ol>
 * Calling {@link #showQuest} again replays the same animation for the new quest.
 * {@link #completeQuest()} removes the corner quest and plays a "QUEST COMPLETE" toast.
 *
 * <p>This class only draws and keeps timing state. Which quest is active is decided by the
 * server-side story system (Stage 3), which will call these methods from a network packet.
 */
public final class QuestHud {

	// ---- timings (milliseconds) ----
	private static final long FADE_IN_MS = 600L;
	private static final long CENTER_HOLD_MS = 10_000L;
	private static final long MOVE_MS = 900L;
	private static final long TOAST_MS = 4_500L;
	private static final long TOAST_FADE_MS = 400L;

	// ---- layout ----
	private static final float CENTER_TITLE_SCALE = 3.5f;
	private static final float CENTER_SUB_SCALE = 1.5f;
	private static final float CORNER_TITLE_SCALE = 1.0f;
	private static final float CORNER_SUB_SCALE = 0.8f;
	private static final int CORNER_MARGIN = 8;

	// ---- colors (RGB, alpha is added at draw time) ----
	private static final int TITLE_RGB = 0xFFFFFF;
	private static final int SUBTITLE_RGB = 0xB8B8B8;
	private static final int COMPLETE_RGB = 0x55FF55;

	private record Quest(String title, String subtitle, long startMs) {
	}

	private record Toast(String title, long startMs) {
	}

	private static Quest current;
	private static Toast toast;

	private QuestHud() {
	}

	/** Registers the HUD layer. Called once from the client entrypoint. */
	public static void register() {
		HudElementRegistry.attachElementAfter(
			VanillaHudElements.TITLE_AND_SUBTITLE,
			Identifier.fromNamespaceAndPath(TheHollowMod.MOD_ID, "quest_hud"),
			QuestHud::render
		);
	}

	/** Shows a new quest (big in the middle first, then in the corner). */
	public static void showQuest(String title, String subtitle) {
		current = new Quest(title, subtitle, Util.getMillis());
	}

	/** Completes the active quest: removes it and plays the completion toast. */
	public static void completeQuest() {
		if (current == null) {
			return;
		}
		toast = new Toast(current.title(), Util.getMillis());
		current = null;
	}

	/** Removes everything from the screen (used when leaving a world). */
	public static void clear() {
		current = null;
		toast = null;
	}

	public static boolean hasActiveQuest() {
		return current != null;
	}

	// ------------------------------------------------------------------ rendering

	private static void render(GuiGraphics graphics, DeltaTracker tickCounter) {
		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;
		int screenW = mc.getWindow().getGuiScaledWidth();
		int screenH = mc.getWindow().getGuiScaledHeight();
		long now = Util.getMillis();

		Quest quest = current;
		if (quest != null) {
			renderQuest(graphics, font, quest, now, screenW, screenH);
		}

		Toast activeToast = toast;
		if (activeToast != null) {
			if (now - activeToast.startMs() > TOAST_MS) {
				toast = null;
			} else {
				renderToast(graphics, font, activeToast, now, screenW);
			}
		}
	}

	private static void renderQuest(GuiGraphics graphics, Font font, Quest quest, long now, int screenW, int screenH) {
		long age = now - quest.startMs();

		float fade = clamp01(age / (float) FADE_IN_MS);
		float move = smooth(clamp01((age - CENTER_HOLD_MS) / (float) MOVE_MS));

		int alpha = (int) (255f * fade);
		if (alpha < 8) {
			return;
		}

		float titleScale = lerp(CENTER_TITLE_SCALE, CORNER_TITLE_SCALE, move);
		float subScale = lerp(CENTER_SUB_SCALE, CORNER_SUB_SCALE, move);
		float align = lerp(0.5f, 1.0f, move); // 0.5 = centered text, 1.0 = right aligned

		float titleW = font.width(quest.title()) * titleScale;
		float subW = font.width(quest.subtitle()) * subScale;
		float titleH = font.lineHeight * titleScale;
		float subH = font.lineHeight * subScale;
		float gap = lerp(8f, 3f, move);

		float blockW = Math.max(titleW, subW);
		float blockH = titleH + gap + subH;

		float anchorX = lerp(screenW / 2f, screenW - CORNER_MARGIN, move);
		float topY = lerp(screenH / 2f - blockH / 2f - 20f, CORNER_MARGIN, move);
		float blockLeft = anchorX - blockW * align;

		// Dark panel behind the small corner quest so it stays readable.
		if (move > 0f) {
			int panelAlpha = (int) (120f * move * fade);
			graphics.fill(
				(int) (blockLeft - 5f), (int) (topY - 4f),
				(int) (blockLeft + blockW + 5f), (int) (topY + blockH + 4f),
				panelAlpha << 24
			);
		}

		float titleX = blockLeft + (blockW - titleW) * align;
		float subX = blockLeft + (blockW - subW) * align;

		drawScaled(graphics, font, quest.title(), titleX, topY, titleScale, withAlpha(TITLE_RGB, alpha));
		drawScaled(graphics, font, quest.subtitle(), subX, topY + titleH + gap, subScale, withAlpha(SUBTITLE_RGB, alpha));
	}

	private static void renderToast(GuiGraphics graphics, Font font, Toast activeToast, long now, int screenW) {
		long age = now - activeToast.startMs();
		float fadeIn = clamp01(age / (float) TOAST_FADE_MS);
		float fadeOut = clamp01((TOAST_MS - age) / (float) TOAST_FADE_MS);
		float visible = Math.min(fadeIn, fadeOut);

		int alpha = (int) (255f * visible);
		if (alpha < 8) {
			return;
		}

		String header = "QUEST COMPLETE";
		String title = activeToast.title();
		float headerScale = 1.5f;
		float titleScale = 1.0f;

		float headerW = font.width(header) * headerScale;
		float titleW = font.width(title) * titleScale;
		float headerH = font.lineHeight * headerScale;
		float titleH = font.lineHeight * titleScale;
		float blockW = Math.max(headerW, titleW);
		float blockH = headerH + 3f + titleH;

		// Slides down from above the screen while fading in.
		float slide = smooth(fadeIn);
		float topY = lerp(-blockH - 10f, 14f, slide);
		float left = (screenW - blockW) / 2f;

		graphics.fill(
			(int) (left - 8f), (int) (topY - 5f),
			(int) (left + blockW + 8f), (int) (topY + blockH + 5f),
			((int) (140f * visible)) << 24
		);

		drawScaled(graphics, font, header, (screenW - headerW) / 2f, topY, headerScale, withAlpha(COMPLETE_RGB, alpha));
		drawScaled(graphics, font, title, (screenW - titleW) / 2f, topY + headerH + 3f, titleScale, withAlpha(TITLE_RGB, alpha));
	}

	/** Draws text at (x, y) with its top-left corner there, scaled by {@code scale}. */
	private static void drawScaled(GuiGraphics graphics, Font font, String text, float x, float y, float scale, int argb) {
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(scale, scale);
		graphics.drawString(font, text, 0, 0, argb, true);
		pose.popMatrix();
	}

	// ------------------------------------------------------------------ helpers

	private static int withAlpha(int rgb, int alpha) {
		return (alpha << 24) | (rgb & 0xFFFFFF);
	}

	private static float clamp01(float value) {
		return value < 0f ? 0f : Math.min(value, 1f);
	}

	private static float lerp(float from, float to, float t) {
		return from + (to - from) * t;
	}

	/** Smoothstep easing: slow start, slow end. */
	private static float smooth(float t) {
		return t * t * (3f - 2f * t);
	}
}
