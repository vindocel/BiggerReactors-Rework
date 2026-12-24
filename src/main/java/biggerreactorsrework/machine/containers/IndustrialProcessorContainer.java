package biggerreactorsrework.machine.containers;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
//? if =26.1.2 || =26.3 {
import net.minecraft.world.item.ItemStack;
import biggerreactorsrework.core.transfer.ItemSlots;
import biggerreactorsrework.core.transfer.SlotsSlot;
import biggerreactorsrework.machine.blocks.IndustrialProcessor;
//?} else if =1.21.1 {
/*import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import biggerreactorsrework.machine.blocks.IndustrialProcessor;
*/
//?}
import biggerreactorsrework.machine.tiles.IndustrialProcessorTile;
import biggerreactorsrework.machine.tiles.impl.IndustrialProcessorItemHandler;
import biggerreactorsrework.core.client.gui.GuiSync;
import biggerreactorsrework.core.registry.ContainerSupplier;
import biggerreactorsrework.core.registry.RegisterContainer;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

@RegisterContainer(name = "industrial_processor")
public class IndustrialProcessorContainer extends AbstractContainerMenu implements GuiSync.IGUIPacketProvider {

    @RegisterContainer.Type
    public static MenuType<IndustrialProcessorContainer> INSTANCE;
    @RegisterContainer.Supplier
    public static final ContainerSupplier SUPPLIER = IndustrialProcessorContainer::new;

    private static final int MACHINE_SLOTS = IndustrialProcessorItemHandler.SLOTS;

    private final Player player;
    private final IndustrialProcessorTile tileEntity;

    public IndustrialProcessorContainer(int windowId, BlockPos blockPos, Player player) {
        super(IndustrialProcessorContainer.INSTANCE, windowId);
        this.player = player;
        this.tileEntity = (IndustrialProcessorTile) player.level().getBlockEntity(blockPos);
        this.getGuiPacket();

        // Populate machine slots.
//? if =26.1.2 || =26.3 {
        if (this.tileEntity != null) {
            ItemSlots handler = tileEntity.getItemHandler();
            // Add input slot.
            this.addSlot(new SlotsSlot(handler, IndustrialProcessorItemHandler.INPUT_SLOT_INDEX, 56, 52));
            // Add output slot.
            this.addSlot(new SlotsSlot(handler, IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, 116, 52) {
                @Override
                public boolean mayPlace(@Nonnull ItemStack stack) {
                    return false;
                }
            });
        }
//?} else if =1.21.1 {
/*        if (this.tileEntity != null) {
            IItemHandler handler = tileEntity.getItemHandler();
            // Add input slot.
            this.addSlot(new SlotItemHandler(handler, IndustrialProcessorItemHandler.INPUT_SLOT_INDEX, 56, 52));
            // Add output slot.
            this.addSlot(new SlotItemHandler(handler, IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, 116, 52) {
                @Override
                public boolean mayPlace(@Nonnull ItemStack stack) {
                    return false;
                }
            });
        }
*/
//?}

        // Populate player inventory.
        this.populatePlayerInventory();
    }

    /**
     * @return The current state of the machine.
     */
    @Nullable
    @Override
    public GuiSync.IGUIPacket getGuiPacket() {
        return this.tileEntity.processorState;
    }

    @Override
    public void executeRequest(String requestName, @Nullable Object requestData) {
//? if =26.1.2 || =26.3 {
        assert this.tileEntity.getLevel() != null;
        if (this.tileEntity.getLevel().isClientSide()) {
            runRequest(requestName, requestData);
//?} else if =1.21.1 {
/*        assert this.tileEntity.getLevel() != null;
        if (this.tileEntity.getLevel().isClientSide) {
            runRequest(requestName, requestData);
*/
//?}
            return;
        }
        this.tileEntity.runRequest(requestName, requestData);
    }

    @Override
    public boolean stillValid(@Nonnull Player player) {
        assert this.tileEntity.getLevel() != null;
        return stillValid(ContainerLevelAccess.create(tileEntity.getLevel(), tileEntity.getBlockPos()),
                player, IndustrialProcessor.INSTANCE);
    }

    @Nonnull
    @Override
    public ItemStack quickMoveStack(@Nonnull Player player, int index) {
        ItemStack itemStackA = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot.hasItem()) {
            ItemStack itemStackB = slot.getItem();
            itemStackA = itemStackB.copy();

            if (index < MACHINE_SLOTS) {
                if (!this.moveItemStackTo(itemStackB, MACHINE_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(itemStackB, IndustrialProcessorItemHandler.INPUT_SLOT_INDEX,
                    IndustrialProcessorItemHandler.INPUT_SLOT_INDEX + 1, false)) {
                return ItemStack.EMPTY;
            }

            if (itemStackB.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return itemStackA;
    }

    /**
     * Draw and initialize the player's inventory.
     */
    private void populatePlayerInventory() {
        int guiOffset = 104;

        // Add player inventory;
        for (int rowIndex = 0; rowIndex < 3; rowIndex++) {
            for (int columnIndex = 0; columnIndex < 9; columnIndex++) {
                this.addSlot(new Slot(player.getInventory(), (columnIndex + rowIndex * 9 + 9),
                        (8 + columnIndex * 18), (guiOffset + rowIndex * 18)));
            }
        }
        // Add player hotbar.
        for (int columnIndex = 0; columnIndex < 9; columnIndex++) {
            this.addSlot(
                    new Slot(player.getInventory(), columnIndex, (8 + columnIndex * 18), (guiOffset + 58)));
        }
    }
    @Override
    public BlockPos machinePos() {
        return this.tileEntity.getBlockPos();
    }
}
