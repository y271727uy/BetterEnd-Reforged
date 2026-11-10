package org.betterx.bclib.client.gui.layout.components;

import org.betterx.bclib.util.ColorHelper;
import org.betterx.bclib.client.gui.layout.components.render.RenderHelper;
import org.betterx.bclib.client.gui.layout.values.Alignment;
import org.betterx.bclib.client.gui.layout.values.Rectangle;
import org.betterx.bclib.client.gui.layout.values.Value;

import net.minecraft.client.gui.GuiGraphics;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class HLine extends CustomRenderComponent {
    private int color = ColorHelper.DEFAULT_TEXT;

    public HLine(Value width, Value height) {
        super(width, height);
        this.vAlign = Alignment.CENTER;
        this.hAlign = Alignment.CENTER;
    }

    public HLine setColor(int color) {
        this.color = color;
        return this;
    }

    @Override
    protected void customRender(
            GuiGraphics guiGraphics,
            int x,
            int y,
            float deltaTicks,
            Rectangle bounds,
            Rectangle clipRect
    ) {
        int top = bounds.height - getContentHeight();
        if (vAlign == Alignment.CENTER) top /= 2;
        else if (vAlign == Alignment.MIN) top = 0;
        RenderHelper.hLine(guiGraphics, 0, bounds.width, top, color);
    }

    @Override
    public int getContentWidth() {
        return 0;
    }

    @Override
    public int getContentHeight() {
        return 1;
    }

    private boolean focused;

    @Override
    public boolean isFocused() {
        return focused;
    }

    @Override
    public void setFocused(boolean bl) {
        focused = bl;
    }
}
