package SkyblockItems.GearKeybinds

import SkyblockItems.isOnHypixel
import me.shedaniel.rei.api.client.REIRuntime
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.client.input.KeyEvent
import net.minecraft.util.StringUtil

internal object GearKeybinds {
    private val Menus = listOf(WardrobeKeybinds, EquipmentKeybinds, LoadoutKeybinds)

    fun Register(Category: KeyMapping.Category) {
        Menus.forEach { it.Register(Category) }
    }

    fun HandleKey(Client: Minecraft, Screen: ContainerScreen, Action: Int, Event: KeyEvent): Boolean {
        if (Screen.focused is EditBox || REIRuntime.getInstance().searchTextField?.isFocused == true) return false
        if (!Client.isOnHypixel || Screen.menu.rowCount != 6) return false
        val Title = StringUtil.stripColor(Screen.title.string)
        val Menu = Menus.firstOrNull { it.Title.matches(Title) } ?: return false
        return Menu.HandleKey(Client, Screen.menu, Action, Event)
    }
}
