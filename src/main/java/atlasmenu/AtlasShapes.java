package atlasmenu;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * Sends a shape made of many one pixel rows to the game as a single element. Filled one by one, each row is placed
 * among all the elements drawn before it, which is what made screens full of rounded boxes slow.
 */
public final class AtlasShapes {
    private static final int STRIDE = 6;
    private static final Field STATE = field("guiRenderState");
    private static final Field SCISSOR = field("scissorStack");
    private static Method peek;

    private int[] data = new int[STRIDE * 16];
    private int size;
    private int minX = Integer.MAX_VALUE;
    private int minY = Integer.MAX_VALUE;
    private int maxX = Integer.MIN_VALUE;
    private int maxY = Integer.MIN_VALUE;

    private static Field field(String name) {
        try {
            Field f = GuiGraphicsExtractor.class.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }

    public void rect(int x0, int y0, int x1, int y1, int argb) {
        gradient(x0, y0, x1, y1, argb, argb);
    }

    public void gradient(int x0, int y0, int x1, int y1, int top, int bottom) {
        if (this.size + STRIDE > this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
        }
        this.data[this.size++] = x0;
        this.data[this.size++] = y0;
        this.data[this.size++] = x1;
        this.data[this.size++] = y1;
        // these go around the mixin that recolours plain fills
        this.data[this.size++] = AtlasPalette.map(top);
        this.data[this.size++] = AtlasPalette.map(bottom);
        this.minX = Math.min(this.minX, x0);
        this.minY = Math.min(this.minY, y0);
        this.maxX = Math.max(this.maxX, x1);
        this.maxY = Math.max(this.maxY, y1);
    }

    public void draw(GuiGraphicsExtractor g) {
        if (this.size == 0) {
            return;
        }
        try {
            Object stack = SCISSOR.get(g);
            if (peek == null) {
                peek = stack.getClass().getDeclaredMethod("peek");
                peek.setAccessible(true);
            }
            ScreenRectangle scissor = (ScreenRectangle) peek.invoke(stack);
            Matrix3x2f pose = new Matrix3x2f(g.pose());
            ScreenRectangle bounds = new ScreenRectangle(this.minX, this.minY, this.maxX - this.minX,
                    this.maxY - this.minY).transformMaxBounds(pose);
            if (scissor != null) {
                bounds = scissor.intersection(bounds);
            }
            if (bounds != null) {
                ((GuiRenderState) STATE.get(g)).addGuiElement(new Element(pose, this.data, this.size, scissor, bounds));
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private record Element(Matrix3x2fc pose, int[] data, int size, ScreenRectangle scissorArea,
                           ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer out) {
            for (int i = 0; i < size; i += STRIDE) {
                int x0 = data[i];
                int y0 = data[i + 1];
                int x1 = data[i + 2];
                int y1 = data[i + 3];
                out.addVertexWith2DPose(pose, x0, y0).setColor(data[i + 4]);
                out.addVertexWith2DPose(pose, x0, y1).setColor(data[i + 5]);
                out.addVertexWith2DPose(pose, x1, y1).setColor(data[i + 5]);
                out.addVertexWith2DPose(pose, x1, y0).setColor(data[i + 4]);
            }
        }

        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }
    }
}
