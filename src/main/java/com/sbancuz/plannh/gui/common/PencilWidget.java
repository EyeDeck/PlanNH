package com.sbancuz.plannh.gui.common;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.ModularUI;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.theme.WidgetThemeKey;
import com.cleanroommc.modularui.widget.Widget;

/** A pencil that marks the text next to it as editable, in the text colour of {@code theme}. */
public class PencilWidget extends Widget<PencilWidget> implements IFlowchartDraggable, Interactable {

    private static final UITexture PENCIL_TEXTURE = UITexture.builder()
        .location(ModularUI.ID, "textures/gui/icons.png")
        .imageSize(256, 256)
        .subAreaXYWH(83, 19, 10, 10)
        .textColorType()
        .name("plannh_pencil")
        .build();
    private static final int PENCIL_SIZE = 9;

    private final FlowchartTextFieldWidget textField;

    public PencilWidget(final FlowchartTextFieldWidget textField, final WidgetThemeKey<?> theme) {
        this.textField = textField;
        name("pencil");
        widgetTheme(theme);
        size(PENCIL_SIZE);
        overlay(PENCIL_TEXTURE);
    }

    @Override
    public @NotNull Result onMousePressed(final int mouseButton) {
        // Consume left clicks so the card doesn't start dragging. ModularUI clears
        // focus after a stopped press, so the tap handler performs the focus.
        return mouseButton == 0 ? Result.SUCCESS : Result.IGNORE;
    }

    @Override
    public @NotNull Result onMouseTapped(final int mouseButton) {
        if (mouseButton != 0) return Result.IGNORE;
        textField.focusAndSelectAll();
        return Result.SUCCESS;
    }

    @Override
    public FlowchartWidget<?, ?> getFlowchartParent() {
        return textField.getFlowchartParent();
    }
}
