package net.commoble.jumbofurnace.client;

import java.util.List;

import org.jspecify.annotations.NonNull;

import net.commoble.jumbofurnace.JumboFurnace;
import net.commoble.jumbofurnace.jumbo_furnace.JumboFurnaceMenu;
import net.commoble.jumbofurnace.recipes.JumboFurnaceRecipe;
import net.commoble.jumbofurnace.recipes.RecipeSorter;
import net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor;
import net.minecraft.world.item.crafting.RecipeMap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister.MenuScreen;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

@Mod(value=JumboFurnace.MODID, dist=Dist.CLIENT) 
public class ClientProxy
{
	public static RecipeSorter recipeSorter = new RecipeSorter(RecipeMap.EMPTY);
	
	private static final MenuScreen MENU_SCREENS = JumboFurnace.defreg(DependentDeferredRegister::createMenuScreens);
	
	public static final DeferredHolder<ScreenConstructor<?, ?>, ScreenConstructor<@NonNull JumboFurnaceMenu, JumboFurnaceScreen>> JUMBO_FURNACE_SCREEN = MENU_SCREENS.registerScreen(JumboFurnace.JUMBO_FURNACE_MENU_TYPE, JumboFurnaceScreen::new);
	
	public ClientProxy(IEventBus modBus)
	{
		IEventBus gameBus = NeoForge.EVENT_BUS;
		gameBus.addListener(ClientProxy::onDatapackSync);
		gameBus.addListener(ClientProxy::onRecipesReceived);
		gameBus.addListener(ClientProxy::onLoggingOut);
	}
	
	private static void onDatapackSync(OnDatapackSyncEvent event)
	{
		event.sendRecipes(JumboFurnace.JUMBO_SMELTING_RECIPE_TYPE.get());
	}
	
	private static void onRecipesReceived(RecipesReceivedEvent event)
	{
		recipeSorter = new RecipeSorter(event.getRecipeMap());
	}
	
	private static void onLoggingOut(LoggingOut event)
	{
		recipeSorter = new RecipeSorter(RecipeMap.EMPTY);
	}
	
	public static List<JumboFurnaceRecipe> getAllSortedFurnaceRecipes()
	{
		return recipeSorter.getAllSortedFurnaceRecipes();
	}
}
