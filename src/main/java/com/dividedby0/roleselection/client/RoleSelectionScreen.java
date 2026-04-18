package com.dividedby0.roleselection.client;

import com.dividedby0.roleselection.config.RoleSelectionConfigData.RoleSelectionOption;
import com.dividedby0.roleselection.network.OpenRoleSelectionPacket;
import com.dividedby0.roleselection.network.RoleSelectionNetwork;
import com.dividedby0.roleselection.network.SubmitRoleSelectionPacket;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class RoleSelectionScreen extends Screen {
    private final OpenRoleSelectionPacket packet;
    private final Component subtitle;
    private RoleList roleList;
    private Button confirmButton;

    public RoleSelectionScreen(OpenRoleSelectionPacket packet) {
        super(Component.literal(packet.title()));
        this.packet = packet;
        this.subtitle = Component.literal(packet.subtitle());
    }

    @Override
    protected void init() {
        int listTop = 52;
        int listBottom = this.height - 50;
        this.roleList = new RoleList(this.minecraft, this.width, this.height, listTop, listBottom, 78);
        for (RoleSelectionOption option : this.packet.options()) {
            this.roleList.addOption(option);
        }
        this.addRenderableWidget(this.roleList);

        this.confirmButton = this.addRenderableWidget(Button.builder(
            Component.translatable("screen.roleselection.confirm"),
            button -> confirmSelection()
        ).bounds(this.width / 2 - 75, this.height - 28, 150, 20).build());
        this.confirmButton.active = false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
        graphics.drawCenteredString(this.font, this.subtitle, this.width / 2, 30, 0xB8B8B8);
        super.render(graphics, mouseX, mouseY, partialTick);

        RoleEntry selected = this.roleList.getSelected();
        Component footer = selected == null
            ? Component.translatable("screen.roleselection.select_prompt").withStyle(ChatFormatting.GRAY)
            : Component.translatable("screen.roleselection.selected", selected.option.name()).withStyle(ChatFormatting.GOLD);
        graphics.drawCenteredString(this.font, footer, this.width / 2, this.height - 42, 0xFFFFFF);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void confirmSelection() {
        RoleEntry selected = this.roleList.getSelected();
        if (selected == null) {
            return;
        }

        RoleSelectionNetwork.sendToServer(new SubmitRoleSelectionPacket(selected.option.id()));
        if (this.minecraft != null) {
            this.minecraft.setScreen(null);
        }
    }

    private class RoleList extends ObjectSelectionList<RoleEntry> {
        RoleList(Minecraft minecraft, int width, int height, int top, int bottom, int itemHeight) {
            super(minecraft, width, height, top, bottom, itemHeight);
        }

        void addOption(RoleSelectionOption option) {
            this.addEntry(new RoleEntry(option));
        }

        @Override
        public int getRowWidth() {
            return Math.min(420, RoleSelectionScreen.this.width - 40);
        }

        @Override
        protected int getScrollbarPosition() {
            return this.x1 - 6;
        }

        @Override
        public void setSelected(RoleEntry entry) {
            super.setSelected(entry);
            if (confirmButton != null) {
                confirmButton.active = entry != null;
            }
        }
    }

    private class RoleEntry extends ObjectSelectionList.Entry<RoleEntry> {
        private final RoleSelectionOption option;

        RoleEntry(RoleSelectionOption option) {
            this.option = option;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float partialTick) {
            boolean selected = RoleSelectionScreen.this.roleList.getSelected() == this;
            int borderColor = selected ? 0xFFE2C15A : hovered ? 0xFF646464 : 0xFF333333;
            int fillColor = selected ? 0xAA382F12 : 0xAA111111;
            graphics.fill(left, top, left + width, top + height, fillColor);
            graphics.fill(left, top, left + width, top + 1, borderColor);
            graphics.fill(left, top + height - 1, left + width, top + height, borderColor);
            graphics.fill(left, top, left + 1, top + height, borderColor);
            graphics.fill(left + width - 1, top, left + width, top + height, borderColor);

            graphics.drawString(font, option.name(), left + 8, top + 6, 0xFFFFFF, false);
            drawWrapped(graphics, Component.literal(option.description()).withStyle(ChatFormatting.GRAY), left + 8, top + 20, width - 16, 0xC8C8C8);
            drawWrapped(graphics, Component.literal("Items: " + option.itemSummary()).withStyle(ChatFormatting.AQUA), left + 8, top + 38, width - 16, 0x8BE0E0);
            drawWrapped(graphics, Component.literal("Effects: " + option.effectSummary()).withStyle(ChatFormatting.LIGHT_PURPLE), left + 8, top + 56, width - 16, 0xD3A8FF);
        }

        private void drawWrapped(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
            List<FormattedCharSequence> lines = font.split(text, width);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                graphics.drawString(font, lines.get(i), x, y + (i * 10), color, false);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            RoleSelectionScreen.this.roleList.setSelected(this);
            return true;
        }

        @Override
        public Component getNarration() {
            return Component.literal(option.name() + ". " + option.description());
        }
    }
}
