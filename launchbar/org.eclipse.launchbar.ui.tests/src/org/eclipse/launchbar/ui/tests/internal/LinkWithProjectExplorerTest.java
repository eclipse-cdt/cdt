/*******************************************************************************
 * Copyright (c) 2026 Renesas Electronics Europe.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.launchbar.ui.tests.internal;

import static org.eclipse.swtbot.eclipse.finder.matchers.WidgetMatcherFactory.withPartName;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.eclipse.core.commands.Command;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferenceDialog;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.launchbar.ui.controls.internal.Activator;
import org.eclipse.launchbar.ui.controls.internal.LinkWithProjectExplorerHandler;
import org.eclipse.launchbar.ui.controls.internal.Messages;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.SWTBot;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotToolbarToggleButton;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.dialogs.PreferencesUtil;
import org.eclipse.ui.handlers.IHandlerService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Tests the Project Explorer linking preference, the Launch Bar toggle button
 * and the toggle command, which must all stay in sync.
 */
@Timeout(value = 2, unit = TimeUnit.MINUTES)
public class LinkWithProjectExplorerTest {

	private static final String PREFERENCE_PAGE_ID = "org.eclipse.launchbar.ui.prefPage"; //$NON-NLS-1$

	private static SWTWorkbenchBot bot;
	private IPreferenceStore store;

	@BeforeAll
	public static void beforeClass() {
		SWTBotPreferences.KEYBOARD_LAYOUT = "EN_US"; //$NON-NLS-1$
		SWTBotPreferences.TIMEOUT = 10000;
		bot = new SWTWorkbenchBot();
	}

	@BeforeEach
	public void before() {
		bot.resetWorkbench();
		for (SWTBotView view : bot.views(withPartName("Welcome"))) { //$NON-NLS-1$
			view.close();
		}
		store = Activator.getDefault().getPreferenceStore();
		store.setToDefault(Activator.PREF_LINK_PROJECT_EXPLORER);
	}

	@AfterEach
	public void after() {
		store.setToDefault(Activator.PREF_LINK_PROJECT_EXPLORER);
	}

	/**
	 * Linking must be off by default, and the toolbar button must not be checked.
	 */
	@Test
	public void linkingIsOffByDefault() {
		assertFalse(store.getDefaultBoolean(Activator.PREF_LINK_PROJECT_EXPLORER));
		SWTBotToolbarToggleButton button = linkButton();
		waitFor(() -> !button.isChecked(), "button should not be checked by default"); //$NON-NLS-1$
	}

	/**
	 * The toggle button must be the last control on the Launch Bar, after the
	 * Launch Target selector.
	 */
	@Test
	public void buttonIsAtRightHandEndOfLaunchBar() {
		SWTBotToolbarToggleButton button = linkButton();
		boolean last = UIThreadRunnable.syncExec(() -> {
			ToolBar toolBar = button.widget.getParent();
			Control[] siblings = toolBar.getParent().getChildren();
			return siblings[siblings.length - 1] == toolBar;
		});
		assertTrue(last, "link button should be the last item of the Launch Bar"); //$NON-NLS-1$
	}

	/**
	 * Changing the preference directly (as the preference page does) must update
	 * the button's checked state.
	 */
	@Test
	public void buttonFollowsPreference() {
		SWTBotToolbarToggleButton button = linkButton();
		store.setValue(Activator.PREF_LINK_PROJECT_EXPLORER, true);
		waitFor(button::isChecked, "button should be checked when linking is on"); //$NON-NLS-1$
		store.setValue(Activator.PREF_LINK_PROJECT_EXPLORER, false);
		waitFor(() -> !button.isChecked(), "button should not be checked when linking is off"); //$NON-NLS-1$
	}

	/**
	 * Clicking the button must toggle the preference on and off, and the button's
	 * checked state must follow.
	 */
	@Test
	public void clickingButtonTogglesPreference() {
		SWTBotToolbarToggleButton button = linkButton();
		button.click();
		waitFor(() -> store.getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER), "click should turn linking on"); //$NON-NLS-1$
		waitFor(button::isChecked, "button should be checked after clicking it"); //$NON-NLS-1$
		button.click();
		waitFor(() -> !store.getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER), "click should turn linking off"); //$NON-NLS-1$
		waitFor(() -> !button.isChecked(), "button should not be checked after clicking it again"); //$NON-NLS-1$
	}

	/**
	 * The toggle command must be defined and must toggle the preference when run
	 * without the button, e.g. from a key binding.
	 */
	@Test
	public void commandTogglesPreference() {
		UIThreadRunnable.syncExec(() -> {
			ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
			Command command = commandService.getCommand(Activator.CMD_TOGGLE_LINK_PROJECT_EXPLORER);
			assertTrue(command.isDefined());
			try {
				PlatformUI.getWorkbench().getService(IHandlerService.class)
						.executeCommand(Activator.CMD_TOGGLE_LINK_PROJECT_EXPLORER, null);
			} catch (Exception e) {
				throw new IllegalStateException(e);
			}
		});
		assertTrue(store.getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER));
	}

	/**
	 * The Launch Bar preference page must show the linking checkbox, and selecting
	 * it then Apply and Close must turn linking on.
	 */
	@Test
	public void preferencePageCheckboxSetsPreference() {
		UIThreadRunnable.asyncExec(() -> {
			PreferenceDialog dialog = PreferencesUtil.createPreferenceDialogOn(null, PREFERENCE_PAGE_ID,
					new String[] { PREFERENCE_PAGE_ID }, null);
			dialog.open();
		});
		SWTBotShell shell = bot.shell("Preferences (Filtered)"); //$NON-NLS-1$
		shell.activate();
		SWTBot dialogBot = shell.bot();
		dialogBot.checkBox(Messages.LaunchBarPreferencePage_LinkWithProjectExplorer).select();
		dialogBot.button("Apply and Close").click(); //$NON-NLS-1$
		bot.waitUntil(Conditions.shellCloses(shell));
		assertTrue(store.getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER));
	}

	/**
	 * The handler must save the toggled value to the preference store's file, so
	 * the setting survives a restart.
	 */
	@Test
	public void toggleSavesPreference() throws IOException {
		File file = Files.createTempFile("linkWithProjectExplorer", ".prefs").toFile(); //$NON-NLS-1$ //$NON-NLS-2$
		try {
			PreferenceStore fileStore = new PreferenceStore(file.getAbsolutePath());
			fileStore.setDefault(Activator.PREF_LINK_PROJECT_EXPLORER, false);

			LinkWithProjectExplorerHandler.toggle(fileStore);
			assertTrue(fileStore.getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER));
			assertFalse(fileStore.needsSaving());

			PreferenceStore reloaded = new PreferenceStore(file.getAbsolutePath());
			reloaded.load();
			assertTrue(reloaded.getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER));

			LinkWithProjectExplorerHandler.toggle(fileStore);
			assertFalse(fileStore.getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER));
		} finally {
			file.delete();
		}
	}

	private static SWTBotToolbarToggleButton linkButton() {
		return bot.toolbarToggleButtonWithTooltip(Messages.LaunchBarControl_LinkWithProjectExplorer);
	}

	private static void waitFor(BooleanSupplier condition, String message) {
		bot.waitUntil(new DefaultCondition() {
			@Override
			public boolean test() {
				return condition.getAsBoolean();
			}

			@Override
			public String getFailureMessage() {
				return message;
			}
		});
	}
}
