package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * 神话宝石镶嵌与孔位数量运行时事件封装（不直接引用 apotheosis 类）：
 * 桥接 1.21.1 官方 CanSocketGemEvent、ItemSocketingEvent 与 GetItemSocketsEvent。
 */
public final class SocketingEventJS {
    private SocketingEventJS() {
    }

    /**
     * 镶嵌资格校验事件（cancel() 等价于禁止本次镶嵌）。
     */
    public static class CanSocket implements KubeEvent {
        private final ItemStack stack;
        private final ItemStack gem;
        @Nullable
        private final String gemId;
        @Nullable
        private final String gemPurity;

        public CanSocket(ItemStack stack, ItemStack gem, @Nullable String gemId, @Nullable String gemPurity) {
            this.stack = stack;
            this.gem = gem;
            this.gemId = gemId;
            this.gemPurity = gemPurity;
        }

        public ItemStack getStack() {
            return stack;
        }

        public ItemStack getGem() {
            return gem;
        }

        @Nullable
        public String getGemId() {
            return gemId;
        }

        @Nullable
        public String getGemPurity() {
            return gemPurity;
        }

        /**
         * 1.20.1 兼容别名：在 1.21.1 中宝石采用 Purity（纯度）替代稀有度，返回当前宝石纯度名。
         */
        @Nullable
        public String getGemRarity() {
            return gemPurity;
        }
    }

    /**
     * 镶嵌结果修改事件（可通过 setOutput 替换最终产物）。
     */
    public static class ModifyResult implements KubeEvent {
        private final ItemStack stack;
        private final ItemStack gem;
        @Nullable
        private final String gemId;
        @Nullable
        private final String gemPurity;
        private ItemStack output;
        private final Consumer<ItemStack> outputSetter;

        public ModifyResult(ItemStack stack, ItemStack gem, @Nullable String gemId, @Nullable String gemPurity,
                            ItemStack output, Consumer<ItemStack> outputSetter) {
            this.stack = stack;
            this.gem = gem;
            this.gemId = gemId;
            this.gemPurity = gemPurity;
            this.output = output;
            this.outputSetter = outputSetter;
        }

        public ItemStack getStack() {
            return stack;
        }

        public ItemStack getGem() {
            return gem;
        }

        @Nullable
        public String getGemId() {
            return gemId;
        }

        @Nullable
        public String getGemPurity() {
            return gemPurity;
        }

        public ItemStack getOutput() {
            return output;
        }

        public void setOutput(ItemStack output) {
            if (output != null) {
                this.output = output;
                this.outputSetter.accept(output);
            }
        }
    }

    /**
     * 动态获取物品孔位数量事件（支持按物品 ID 过滤订阅以保证性能）。
     */
    public static class GetSockets implements KubeEvent {
        private final ItemStack stack;
        private int sockets;
        private final IntConsumer socketsSetter;

        public GetSockets(ItemStack stack, int sockets, IntConsumer socketsSetter) {
            this.stack = stack;
            this.sockets = sockets;
            this.socketsSetter = socketsSetter;
        }

        public ItemStack getStack() {
            return stack;
        }

        public int getSockets() {
            return sockets;
        }

        public void setSockets(int sockets) {
            this.sockets = Math.max(0, sockets);
            this.socketsSetter.accept(this.sockets);
        }

        public void addSockets(int delta) {
            setSockets(this.sockets + delta);
        }
    }
}
