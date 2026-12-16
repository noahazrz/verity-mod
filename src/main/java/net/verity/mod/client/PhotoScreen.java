package net.verity.mod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.verity.mod.PhotoPayload;
import net.verity.mod.UrlUtil;

/** Menu del bloque de fotos: pega la URL de una imagen (o elige un emoji). */
public class PhotoScreen extends Screen {
    private final BlockPos pos;
    private final String current;
    private EditBox url;

    public PhotoScreen(BlockPos pos, String current) {
        super(Component.translatable("gui.verity.photo.title"));
        this.pos = pos;
        this.current = UrlUtil.isEmoji(current) ? "" : current;
    }

    @Override
    protected void init() {
        int boxWidth = Math.min(300, this.width - 40);
        int left = (this.width - boxWidth) / 2;
        int top = this.height / 2 - 30;

        url = new EditBox(this.font, left, top, boxWidth, 20, Component.translatable("gui.verity.photo.url"));
        url.setMaxLength(UrlUtil.MAX_LENGTH);
        url.setValue(current);
        this.addRenderableWidget(url);
        this.setFocused(url);

        int third = (boxWidth - 8) / 3;
        this.addRenderableWidget(Button.builder(Component.translatable("gui.verity.photo.apply"), b -> apply())
            .bounds(left, top + 28, third, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.verity.photo.emoji"),
                b -> this.minecraft.gui.setScreen(new EmojiScreen(pos, this)))
            .bounds(left + third + 4, top + 28, third, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.verity.photo.clear"), b -> send(""))
            .bounds(left + 2 * (third + 4), top + 28, third, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
            .bounds(left, top + 52, boxWidth, 20).build());
    }

    private void apply() {
        String value = url.getValue().trim();
        if (!UrlUtil.isValid(value)) {
            url.setTextColor(0xFFFF5555);
            return;
        }
        send(value);
    }

    private void send(String value) {
        ClientPlayNetworking.send(new PhotoPayload(pos, value));
        this.minecraft.gui.setScreen(null);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        String title = this.title.getString();
        int top = this.height / 2 - 30;
        graphics.text(this.font, title, (this.width - this.font.width(title)) / 2, top - 26, 0xFFFFFFFF, true);
        String hint = Component.translatable("gui.verity.photo.hint").getString();
        graphics.text(this.font, hint, (this.width - this.font.width(hint)) / 2, top - 12, 0xFFAAAAAA, true);
    }
}
