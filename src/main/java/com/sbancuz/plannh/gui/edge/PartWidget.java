package com.sbancuz.plannh.gui.edge;

import javax.annotation.Nullable;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widget.sizer.Area;
import com.sbancuz.plannh.api.PlanAPI;
import com.sbancuz.plannh.gui.LangScope;
import com.sbancuz.plannh.gui.common.DoubleClick;
import com.sbancuz.plannh.gui.node.PortWidget;
import com.sbancuz.plannh.gui.route.ArrowPart;
import com.sbancuz.plannh.gui.tooltips.TooltipBuilder;
import com.sbancuz.plannh.gui.tooltips.TooltipBuilder.Modifier;

import it.unimi.dsi.fastutil.ints.IntList;
import lombok.Getter;

/**
 * A {@code PartWidget} is the widget of one {@link ArrowPart}. A left click on a part of one edge removes the edge on
 * release. Dragging a part pans the canvas without deleting it. A left click on a trunk doesn't remove an edge, and the
 * player gets a message with the number of edges of the trunk. A double click takes the port of a knot branch out of
 * the knot. The mouse passes through a widget that isn't interactive.
 */
public final class PartWidget extends Widget<PartWidget> implements Interactable {

    private static final LangScope ARROW = LangScope.ROOT.child("gui.arrow");

    private final ArrowLayer layer;
    private final boolean isInteractive;
    @Getter
    private @Nullable ArrowPart part;
    private final Area placed = new Area();
    private IDrawable[] layers = new IDrawable[0];
    private final DoubleClick doubleClick = new DoubleClick();

    private @Nullable ArrowPart pressedPart;
    private int pressedEdge;
    private int pressMouseX, pressMouseY;
    private boolean dragged;
    private boolean untieOnRelease;

    public PartWidget(final ArrowLayer layer, final boolean isInteractive) {
        this.layer = layer;
        this.isInteractive = isInteractive;
        name("arrow.part");
        if (isInteractive) tooltipBuilder(TooltipBuilder.build(ARROW, this::writeTooltip)).tooltipAutoUpdate(true);
    }

    /**
     * Show {@code shownPart} in {@code box}. {@code layers} are drawn from the bottom up. {@code shownPart} is null for
     * a widget that isn't a part of a net, such as the light over the slot of an icon.
     */
    public void show(@Nullable final ArrowPart shownPart, final Area box, final IDrawable... layers) {
        part = shownPart;
        this.layers = layers;
        placed.set(box.x, box.y, box.w(), box.h());
        // `drawTree()` of MUI2 calls `drawBackground()` on each child before the layout of any child, and
        // `drawOverlay()` after the layout. Draw the part as an overlay
        overlay(layers);
        pos(box.x, box.y);
        size(box.w(), box.h());
        markTooltipDirty();
    }

    public boolean isPlacedAt(final Area box) {
        return placed.x == box.x && placed.y == box.y && placed.w() == box.w() && placed.h() == box.h();
    }

    /** Write the tooltip of the port of {@link ArrowLayer#findPortOf}, then the click hint while Alt is down. */
    private void writeTooltip(final TooltipBuilder out) {
        if (part == null) return;

        final PortWidget port = findPort();
        if (port != null) port.writeTooltip(out);

        final IntList edgeIds = part.edgeIds();
        out.detailWhileDown(Modifier.ALT, alt -> {
            if (part.isTrunk()) alt.hint("shared", edgeIds.size());
            else if (layer.isKnotBranch(edgeIds.getInt(0))) alt.hint("untie");
            else alt.hint("remove");
        });
    }

    /** Return the port of {@link ArrowLayer#findPortOf} for the first edge of the part. */
    public @Nullable PortWidget findPort() {
        if (part == null) return null;
        return layer.findPortOf(
            part.edgeIds()
                .getInt(0));
    }

    @Override
    public @NotNull Result onMousePressed(final int mouseButton) {
        if (!(mouseButton == 0 && isInteractive && part != null)) return Result.IGNORE;

        pressedPart = part;
        pressedEdge = part.edgeIds()
            .getInt(0);
        pressMouseX = getContext().getAbsMouseX();
        pressMouseY = getContext().getAbsMouseY();
        dragged = false;
        untieOnRelease = !part.isTrunk() && layer.isKnotBranch(pressedEdge) && doubleClick.completesWithPress();
        layer.getCanvas()
            .onDragStart(mouseButton);
        return Result.SUCCESS;
    }

    @Override
    public void onMouseDrag(final int mouseButton, final long timeSinceClick) {
        if (pressedPart == null || mouseButton != 0) return;
        if (getContext().getAbsMouseX() == pressMouseX && getContext().getAbsMouseY() == pressMouseY) return;
        dragged = true;
        layer.getCanvas()
            .onDrag(mouseButton, timeSinceClick);
    }

    @Override
    public @NotNull Result onMouseTapped(final int mouseButton) {
        if (mouseButton == 0) finishPress();
        return mouseButton == 0 ? Result.SUCCESS : Result.IGNORE;
    }

    @Override
    public boolean onMouseRelease(final int mouseButton) {
        if (mouseButton != 0 || pressedPart == null) return false;
        finishPress();
        return true;
    }

    private void finishPress() {
        final ArrowPart pressed = pressedPart;
        if (pressed == null) return;
        final int id = pressedEdge;
        final boolean wasDragged = dragged || getContext().getAbsMouseX() != pressMouseX
            || getContext().getAbsMouseY() != pressMouseY;
        pressedPart = null;
        layer.getCanvas()
            .onDragEnd(true);
        if (wasDragged) return;
        if (pressed.isTrunk()) {
            PlanAPI.showMessage(
                "plannh.gui.arrow.shared",
                pressed.edgeIds()
                    .size());
        } else if (!layer.isKnotBranch(id)) {
            layer.popEdge(id);
            layer.removeEdge(id);
        } else if (untieOnRelease) {
            layer.popEdge(id);
            layer.untieBranch(id);
        }
    }

    void popEdge(final int edgeId) {
        if (part != null && part.edgeIds()
            .contains(edgeId)) pop();
    }

    /** Leave a short animated copy of this part while its edge is removed. */
    private void pop() {
        if (part == null) return;
        layer.getCanvas()
            .child(new LinkDeletionAnimation(new Area(placed), layers));
    }

    @Override
    public boolean canHover() {
        // the player ties a knot by releasing a dragged port on the arrow while Ctrl is down
        return isInteractive && (!getContext().hasDraggable() || Interactable.hasControlDown());
    }
}
