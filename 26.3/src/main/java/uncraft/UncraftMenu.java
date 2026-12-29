package uncraft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class UncraftMenu extends AbstractContainerMenu {
    // slot 0 = input, 1..9 = outputs, 10..45 = player inventory
    private final Player player;
    private final SimpleContainer output = new SimpleContainer(9);
    private final SimpleContainer input = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            refresh();
        }
    };
    private Uncrafting current;
    private boolean committed; // true = input is paid, outputs are real items

    private final ContainerLevelAccess access;

    public UncraftMenu(int syncId, Inventory inventory) {
        this(syncId, inventory, ContainerLevelAccess.NULL);
    }

    public UncraftMenu(int syncId, Inventory inventory, ContainerLevelAccess access) {
        super(Uncraft.MENU, syncId);
        this.access = access;
        this.player = inventory.player;
        addSlot(new Slot(input, 0, 36, 35));
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(output, i, 94 + i % 3 * 18, 17 + i / 3 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public void onTake(Player taker, ItemStack stack) {
                    commit();
                    super.onTake(taker, stack);
                }
            });
        }
        addStandardInventorySlots(inventory, 8, 84);
    }

    private void refresh() {
        if (committed || !(player.level() instanceof ServerLevel level)) return;
        current = Uncrafting.find(level, input.getItem(0));
        for (int i = 0; i < 9; i++) {
            output.setItem(i, current == null ? ItemStack.EMPTY : current.result()[i].copy());
        }
    }

    private void commit() {
        if (committed || current == null || !(player instanceof ServerPlayer serverPlayer)) return;
        committed = true;
        input.getItem(0).shrink(current.cost());
        input.setChanged();
        dropExperience(current.enchantmentCost());
    }

    // same formula as the grindstone: half of the total cost plus a random bonus
    private void dropExperience(int cost) {
        if (cost <= 0) return;
        int half = (int) Math.ceil(cost / 2.0);
        access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel) {
                ExperienceOrb.award(serverLevel, Vec3.atCenterOf(pos).add(0.0, 0.6, 0.0),
                        half + serverLevel.getRandom().nextInt(half));
            }
        });
    }

    public ContainerLevelAccess access() {
        return access;
    }

    @Override
    public void broadcastChanges() {
        if (committed && output.isEmpty()) {
            committed = false;
            refresh();
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player taker, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        if (index >= 1 && index < 10) {
            uncraftAll(taker);
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 10, 46, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    // shift-click: take everything and keep uncrafting while there is input and room
    private void uncraftAll(Player taker) {
        if (!(taker instanceof ServerPlayer)) return;
        while (current != null) {
            commit();
            boolean allMoved = true;
            for (int i = 1; i < 10; i++) {
                Slot slot = slots.get(i);
                ItemStack stack = slot.getItem();
                if (stack.isEmpty()) continue;
                moveItemStackTo(stack, 10, 46, true);
                if (stack.isEmpty()) {
                    slot.set(ItemStack.EMPTY);
                } else {
                    slot.setChanged();
                    allMoved = false;
                }
            }
            if (!allMoved) return;
            committed = false;
            refresh();
        }
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput type, Player taker) {
        if (type == ContainerInput.PICKUP_ALL && slotIndex >= 1 && slotIndex < 10) {
            collect(taker);
            return;
        }
        super.clicked(slotIndex, buttonNum, type, taker);
    }

    // double-click on a result: gather this item from the one object being uncrafted, nothing more
    private void collect(Player taker) {
        if (!(taker instanceof ServerPlayer) || !committed) return;
        ItemStack carried = getCarried();
        if (carried.isEmpty()) return;
        for (int i = 1; i < 10; i++) {
            Slot slot = slots.get(i);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, carried)) continue;
            int amount = Math.min(carried.getMaxStackSize() - carried.getCount(), stack.getCount());
            if (amount <= 0) return;
            carried.grow(amount);
            stack.shrink(amount);
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
        }
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot slot) {
        // the client does not know "committed", it has to send the double-click to the server
        return (slot.container != output || committed || !(player instanceof ServerPlayer)) && super.canTakeItemForPickAll(carried, slot);
    }

    @Override
    public boolean stillValid(Player user) {
        return stillValid(access, user, Blocks.CRAFTING_TABLE);
    }

    @Override
    public void removed(Player user) {
        super.removed(user);
        if (user instanceof ServerPlayer) {
            clearContainer(user, input);
            if (committed) clearContainer(user, output);
        }
    }
}
