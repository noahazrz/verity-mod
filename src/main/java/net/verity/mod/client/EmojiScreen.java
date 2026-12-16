package net.verity.mod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.verity.mod.PhotoPayload;
import net.verity.mod.UrlUtil;

import java.util.List;

/** Menu del bloque emoji: buscador por nombre (ingles o espanol) y rejilla paginada con todos los emojis. */
public class EmojiScreen extends Screen {
    private static final int CELL = 20;
    private static final int STRIDE = 22;

    private final BlockPos pos;
    private final Screen parent;

    private String query = "";
    private List<EmojiIndex.Entry> filtered = List.of();
    private int page = 0;

    private EditBox search;
    private Button[] cells = new Button[0];
    private Button prev;
    private Button next;
    private int cols;
    private int rows;
    private int gridLeft;
    private int gridTop;

    public EmojiScreen(BlockPos pos, Screen parent) {
        super(Component.translatable("gui.verity.emoji.title"));
        this.pos = pos;
        this.parent = parent;
    }

    @Override
    protected void init() {
        cols = Math.max(6, Math.min(14, (this.width - 40) / STRIDE));
        rows = Math.max(3, Math.min(8, (this.height - 100) / STRIDE));
        int gridWidth = cols * STRIDE - (STRIDE - CELL);
        gridLeft = (this.width - gridWidth) / 2;
        gridTop = 52;

        search = new EditBox(this.font, gridLeft, 28, gridWidth, 18, Component.translatable("gui.verity.emoji.search"));
        search.setMaxLength(64);
        search.setValue(query);
        search.setResponder(text -> {
            query = text;
            page = 0;
            applyFilter();
        });
        this.addRenderableWidget(search);
        this.setFocused(search);

        cells = new Button[cols * rows];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                final int slot = r * cols + c;
                Button button = Button.builder(Component.empty(), b -> pick(slot))
                    .bounds(gridLeft + c * STRIDE, gridTop + r * STRIDE, CELL, CELL)
                    .build();
                cells[slot] = this.addRenderableWidget(button);
            }
        }

        int navY = gridTop + rows * STRIDE + 4;
        int mid = this.width / 2;
        prev = this.addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; refresh(); })
            .bounds(mid - 110, navY, 30, 20).build());
        next = this.addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; refresh(); })
            .bounds(mid + 80, navY, 30, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
            .bounds(mid - 50, navY, 100, 20).build());

        applyFilter();
    }

    private void applyFilter() {
        filtered = EmojiIndex.search(query);
        refresh();
    }

    private int perPage() {
        return cols * rows;
    }

    private void refresh() {
        int pages = Math.max(1, (filtered.size() + perPage() - 1) / perPage());
        page = Math.max(0, Math.min(page, pages - 1));
        for (int slot = 0; slot < cells.length; slot++) {
            boolean exists = page * perPage() + slot < filtered.size();
            cells[slot].visible = exists;
            cells[slot].active = exists;
        }
        prev.active = page > 0;
        next.active = (page + 1) * perPage() < filtered.size();
    }

    private void pick(int slot) {
        int index = page * perPage() + slot;
        if (index >= filtered.size()) return;
        ClientPlayNetworking.send(new PhotoPayload(pos, UrlUtil.EMOJI_PREFIX + filtered.get(index).code()));
        this.minecraft.gui.setScreen(null);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        String title = this.title.getString();
        graphics.text(this.font, title, (this.width - this.font.width(title)) / 2, 12, 0xFFFFFFFF, true);

        String hoverName = null;
        for (int slot = 0; slot < cells.length; slot++) {
            Button cell = cells[slot];
            if (!cell.visible) continue;
            EmojiIndex.Entry entry = filtered.get(page * perPage() + slot);
            graphics.blit(RenderPipelines.GUI_TEXTURED, entry.texture(), cell.getX() + 2, cell.getY() + 2, 0, 0, 16, 16, 32, 32, 32, 32);
            if (mouseX >= cell.getX() && mouseX < cell.getX() + CELL && mouseY >= cell.getY() && mouseY < cell.getY() + CELL) {
                hoverName = entry.displayName();
            }
        }

        int pages = Math.max(1, (filtered.size() + perPage() - 1) / perPage());
        String info = (page + 1) + " / " + pages + "  (" + filtered.size() + ")";
        int navY = gridTop + rows * STRIDE + 4;
        graphics.text(this.font, info, (this.width - this.font.width(info)) / 2, navY + 26, 0xFFAAAAAA, true);

        String label = hoverName != null ? hoverName : (filtered.isEmpty() ? Component.translatable("gui.verity.emoji.none").getString() : "");
        if (!label.isEmpty()) {
            graphics.text(this.font, label, (this.width - this.font.width(label)) / 2, navY + 38, 0xFFFFFF55, true);
        }
    }
}
