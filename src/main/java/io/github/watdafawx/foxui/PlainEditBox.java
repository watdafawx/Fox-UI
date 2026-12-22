package io.github.watdafawx.foxui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Marks a vanilla {@link EditBox} whose text, hint and suggestion should be drawn without drop shadow. Fox UI has no mixins, so this
 * class alone changes nothing: the consuming mod removes the shadow with its own {@code EditBoxNoShadowMixin}, which targets it.
 * Vanilla draws a text field's text with a shadow, which on a light panel puts a dark smear
 * behind dark text. Use this instead of {@code new EditBox(...)} for any field a screen paints its own background for; use
 * {@link KitEditBox} when the field should also draw the AE2 field background.
 */
public class PlainEditBox extends EditBox {
    public PlainEditBox(Font font, int x, int y, int w, int h, Component narration) {
        super(font, x, y, w, h, narration);
    }
}
