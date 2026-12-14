package com.hp.apotheosisjs.kubejs.event;

import com.hp.apotheosisjs.kubejs.wrapper.ApothGemWrapper;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.shadowsoffire.apotheosis.adventure.event.GetItemSocketsEvent;
import dev.shadowsoffire.apotheosis.adventure.event.ItemSocketingEvent;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * 神话宝石镶嵌与孔位数量运行时事件封装：
 * 桥接官方 ItemSocketingEvent.CanSocket、ItemSocketingEvent.ModifyResult 与 GetItemSocketsEvent。
 */
public final class SocketingEventJS {
    private SocketingEventJS() {
    }

    /**
     * 镶嵌资格校验事件（cancel() 等价于禁止本次镶嵌）。
     */
    public static class CanSocket extends EventJS {
        private final ItemSocketingEvent.CanSocket forgeEvent;

        public CanSocket(ItemSocketingEvent.CanSocket forgeEvent) {
            this.forgeEvent = forgeEvent;
        }

        public ItemStack getStack() {
            return forgeEvent.getInputStack();
        }

        public ItemStack getGem() {
            return forgeEvent.getInputGem();
        }

        @Nullable
        public String getGemId() {
            return ApothGemWrapper.getGemId(forgeEvent.getInputGem());
        }

        @Nullable
        public String getGemRarity() {
            return ApothGemWrapper.getGemRarity(forgeEvent.getInputGem());
        }
    }

    /**
     * 镶嵌结果修改事件（可通过 setOutput 替换最终产物）。
     */
    public static class ModifyResult extends EventJS {
        private final ItemSocketingEvent.ModifyResult forgeEvent;

        public ModifyResult(ItemSocketingEvent.ModifyResult forgeEvent) {
            this.forgeEvent = forgeEvent;
        }

        public ItemStack getStack() {
            return forgeEvent.getInputStack();
        }

        public ItemStack getGem() {
            return forgeEvent.getInputGem();
        }

        @Nullable
        public String getGemId() {
            return ApothGemWrapper.getGemId(forgeEvent.getInputGem());
        }

        public ItemStack getOutput() {
            return forgeEvent.getOutput();
        }

        public void setOutput(ItemStack output) {
            if (output != null) {
                forgeEvent.setOutput(output);
            }
        }
    }

    /**
     * 动态获取物品孔位数量事件（支持通过 Extra.ID 按物品 ID 订阅以保证性能）。
     */
    public static class GetSockets extends EventJS {
        private final GetItemSocketsEvent forgeEvent;

        public GetSockets(GetItemSocketsEvent forgeEvent) {
            this.forgeEvent = forgeEvent;
        }

        public ItemStack getStack() {
            return forgeEvent.getStack();
        }

        public int getSockets() {
            return forgeEvent.getSockets();
        }

        public void setSockets(int sockets) {
            forgeEvent.setSockets(Math.max(0, sockets));
        }

        public void addSockets(int delta) {
            forgeEvent.setSockets(Math.max(0, forgeEvent.getSockets() + delta));
        }
    }
}
