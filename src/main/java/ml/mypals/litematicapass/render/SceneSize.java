package ml.mypals.litematicapass.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Method;

public final class SceneSize {
	private static final boolean SUPER_RESOLUTION_LOADED =
			FabricLoader.getInstance().isModLoaded("super_resolution");
	private static final boolean GGTU_LOADED =
			FabricLoader.getInstance().isModLoaded("resolutionscaler");

	private static Method srRenderWidth;
	private static Method srRenderHeight;
	private static boolean srLooked;

	public static boolean mergeStretched() {
		return width() < Math.max(1, Minecraft.getInstance().getWindow().getWidth())
			|| height() < Math.max(1, Minecraft.getInstance().getWindow().getHeight());
	}

	public static int width() {
		Integer ggtu = ggtuSize(true);
		if (ggtu != null) return ggtu;
		int window = Math.max(1, Minecraft.getInstance().getWindow().getWidth());
		Integer render = superResolutionSize(true);
		return render == null ? window : render;
	}

	public static int height() {
		Integer ggtu = ggtuSize(false);
		if (ggtu != null) return ggtu;
		int window = Math.max(1, Minecraft.getInstance().getWindow().getHeight());
		Integer render = superResolutionSize(false);
		return render == null ? window : render;
	}

	/** GGTU renders into a smaller internal main target than the window. */
	private static Integer ggtuSize(boolean width) {
		if (!GGTU_LOADED) {
			return null;
		}
		try {
			RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
			if (main == null) {
				return null;
			}
			return Math.max(1, width ? main.width : main.height);
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static Integer superResolutionSize(boolean width) {
		lookUpSuperResolution();
		if (srRenderWidth == null) {
			return null;
		}
		try {
			return (Integer) (width ? srRenderWidth : srRenderHeight).invoke(null);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}

	private static void lookUpSuperResolution() {
		if (srLooked || !SUPER_RESOLUTION_LOADED) {
			return;
		}
		srLooked = true;
		for (String className : new String[] {
			"io.homo.superresolution.api.SuperResolutionAPI",
			"io.homo.superresolution.common.minecraft.handler.RenderHandlerManager"
		}) {
			try {
				Class<?> type = Class.forName(className);
				srRenderWidth = type.getMethod("getRenderWidth");
				srRenderHeight = type.getMethod("getRenderHeight");
				return;
			} catch (ReflectiveOperationException | LinkageError e) {
				srRenderWidth = null;
				srRenderHeight = null;
			}
		}
	}
}
