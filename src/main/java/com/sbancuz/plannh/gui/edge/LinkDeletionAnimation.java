package com.sbancuz.plannh.gui.edge;

import com.cleanroommc.modularui.animation.Animator;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widget.sizer.Area;

/** A short scale pulse of a link part after its edge is deleted. */
final class LinkDeletionAnimation extends Widget<LinkDeletionAnimation> {

    private static final int DURATION_MS = 180;
    private final IDrawable[] layers;
    private final Animator animation = new Animator().duration(DURATION_MS)
        .onFinish(() -> { if (isValid()) ((ParentWidget<?>) getParent()).remove(this); });

    LinkDeletionAnimation(final Area box, final IDrawable[] layers) {
        this.layers = layers;
        name("arrow.deletePop");
        pos(box.x, box.y);
        size(box.w(), box.h());
    }

    @Override
    public void onInit() {
        super.onInit();
        animation.animate();
    }

    @Override
    public void drawOverlay(final ModularGuiContext context, final WidgetThemeEntry<?> widgetTheme) {
        final float progress = animation.getValue();
        final float scale = 1 + 0.4f * (float) Math.sin(progress * Math.PI);
        final int baseWidth = getArea().width;
        final int baseHeight = getArea().height;
        final boolean scaleX = baseHeight >= baseWidth;
        final boolean scaleY = baseWidth >= baseHeight;
        final int width = Math.max(1, Math.round(baseWidth * (scaleX ? scale : 1)));
        final int height = Math.max(1, Math.round(baseHeight * (scaleY ? scale : 1)));
        final int x = (baseWidth - width) / 2;
        final int y = (baseHeight - height) / 2;
        for (final IDrawable layer : layers) layer.draw(context, x, y, width, height, widgetTheme.getTheme());
    }

    @Override
    public boolean canHover() {
        return false;
    }

    @Override
    public boolean canHoverThrough() {
        return true;
    }

    @Override
    public boolean canClickThrough() {
        return true;
    }

    @Override
    public void dispose() {
        animation.stop(true);
        super.dispose();
    }
}
