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
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.allOf;
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.widgetOfType;
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.withTooltip;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.eclipse.core.commands.Command;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferenceDialog;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.launchbar.ui.controls.internal.Activator;
import org.eclipse.launchbar.ui.controls.internal.CLaunchButton;
import org.eclipse.launchbar.ui.controls.internal.ConfigSelector;
import org.eclipse.launchbar.ui.controls.internal.LinkWithSelectionHandler;
import org.eclipse.launchbar.ui.controls.internal.Messages;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.SWTBot;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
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
 * SWTBot tests for the Link with Selection preference, the Launch Bar toggle
 * button and the toggle command, which must all stay in sync.
 */
@Timeout(value = 2, unit = TimeUnit.MINUTES)
public class LinkWithSelectionTest {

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
		store.setToDefault(Activator.PREF_LINK_WITH_SELECTION);
	}

	@AfterEach
	public void after() {
		store.setToDefault(Activator.PREF_LINK_WITH_SELECTION);
	}

	/**
	 * Linking must be off by default, and the toolbar button must not be checked.
	 */
	@Test
	public void linkingIsOffByDefault() {
		assertFalse(store.getDefaultBoolean(Activator.PREF_LINK_WITH_SELECTION));
		CLaunchButton button = linkButton();
		waitFor(() -> !isChecked(button), "button should not be checked by default"); //$NON-NLS-1$
	}

	/**
	 * The toggle button must follow the launch configuration selector (the
	 * middle dropdown), and come before the "on" label of the Launch Target
	 * selector when that is shown.
	 */
	@Test
	public void buttonFollowsLaunchConfigurationSelector() {
		CLaunchButton button = linkButton();
		UIThreadRunnable.syncExec(() -> {
			Control[] siblings = button.getParent().getChildren();
			int index = Arrays.asList(siblings).indexOf(button);
			assertTrue(index > 0 && siblings[index - 1] instanceof ConfigSelector,
					"link button should follow the launch configuration selector"); //$NON-NLS-1$
			if (index + 1 < siblings.length) {
				assertTrue(siblings[index + 1] instanceof Label, "link button should come before the \"on\" label"); //$NON-NLS-1$
			}
		});
	}

	/**
	 * The toggle button must be the same size as the Launch Bar's Stop button
	 * (the Launch button's tooltip changes with the launch mode, so the Stop
	 * button is easier to find).
	 */
	@Test
	public void buttonIsSameSizeAsStopButton() {
		CLaunchButton button = linkButton();
		CLaunchButton stopButton = launchBarButton(Messages.LaunchBarControl_Stop);
		Point size = UIThreadRunnable.syncExec(button::getSize);
		Point stopSize = UIThreadRunnable.syncExec(stopButton::getSize);
		assertEquals(stopSize, size);
	}

	/**
	 * Changing the preference directly (as the preference page does) must update
	 * the button's checked state.
	 */
	@Test
	public void buttonFollowsPreference() {
		CLaunchButton button = linkButton();
		store.setValue(Activator.PREF_LINK_WITH_SELECTION, true);
		waitFor(() -> isChecked(button), "button should be checked when linking is on"); //$NON-NLS-1$
		store.setValue(Activator.PREF_LINK_WITH_SELECTION, false);
		waitFor(() -> !isChecked(button), "button should not be checked when linking is off"); //$NON-NLS-1$
	}

	/**
	 * Clicking the button must toggle the preference on and off, and the button's
	 * checked state must follow.
	 */
	@Test
	public void clickingButtonTogglesPreference() {
		CLaunchButton button = linkButton();
		click(button);
		waitFor(() -> store.getBoolean(Activator.PREF_LINK_WITH_SELECTION), "click should turn linking on"); //$NON-NLS-1$
		waitFor(() -> isChecked(button), "button should be checked after clicking it"); //$NON-NLS-1$
		click(button);
		waitFor(() -> !store.getBoolean(Activator.PREF_LINK_WITH_SELECTION), "click should turn linking off"); //$NON-NLS-1$
		waitFor(() -> !isChecked(button), "button should not be checked after clicking it again"); //$NON-NLS-1$
	}

	/**
	 * The toggle command must be defined and must toggle the preference when run
	 * without the button, e.g. from a key binding.
	 */
	@Test
	public void commandTogglesPreference() {
		UIThreadRunnable.syncExec(() -> {
			ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
			Command command = commandService.getCommand(Activator.CMD_TOGGLE_LINK_WITH_SELECTION);
			assertTrue(command.isDefined());
			try {
				PlatformUI.getWorkbench().getService(IHandlerService.class)
						.executeCommand(Activator.CMD_TOGGLE_LINK_WITH_SELECTION, null);
			} catch (Exception e) {
				throw new IllegalStateException(e);
			}
		});
		assertTrue(store.getBoolean(Activator.PREF_LINK_WITH_SELECTION));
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
		dialogBot.checkBox(Messages.LaunchBarPreferencePage_LinkWithSelection).select();
		dialogBot.button("Apply and Close").click(); //$NON-NLS-1$
		bot.waitUntil(Conditions.shellCloses(shell));
		assertTrue(store.getBoolean(Activator.PREF_LINK_WITH_SELECTION));
	}

	/**
	 * The handler must save the toggled value to the preference store's file, so
	 * the setting survives a restart.
	 */
	@Test
	public void toggleSavesPreference() throws IOException {
		File file = Files.createTempFile("linkWithSelection", ".prefs").toFile(); //$NON-NLS-1$ //$NON-NLS-2$
		try {
			PreferenceStore fileStore = new PreferenceStore(file.getAbsolutePath());
			fileStore.setDefault(Activator.PREF_LINK_WITH_SELECTION, false);

			LinkWithSelectionHandler.toggle(fileStore);
			assertTrue(fileStore.getBoolean(Activator.PREF_LINK_WITH_SELECTION));
			assertFalse(fileStore.needsSaving());

			PreferenceStore reloaded = new PreferenceStore(file.getAbsolutePath());
			reloaded.load();
			assertTrue(reloaded.getBoolean(Activator.PREF_LINK_WITH_SELECTION));

			LinkWithSelectionHandler.toggle(fileStore);
			assertFalse(fileStore.getBoolean(Activator.PREF_LINK_WITH_SELECTION));
		} finally {
			file.delete();
		}
	}

	private static CLaunchButton linkButton() {
		return launchBarButton(Messages.LaunchBarControl_LinkWithSelection);
	}

	private static CLaunchButton launchBarButton(String tooltip) {
		return bot.widget(allOf(widgetOfType(CLaunchButton.class), withTooltip(tooltip)));
	}

	private static boolean isChecked(CLaunchButton button) {
		return UIThreadRunnable.syncExec(button::isChecked);
	}

	/**
	 * Clicks the button by sending it the mouse events of a click, as SWT
	 * events, so the test does not depend on the real mouse pointer.
	 */
	private static void click(CLaunchButton button) {
		UIThreadRunnable.syncExec(() -> {
			Point size = button.getSize();
			for (int type : new int[] { SWT.MouseEnter, SWT.MouseDown, SWT.MouseUp, SWT.MouseExit }) {
				Event event = new Event();
				event.button = 1;
				event.x = size.x / 2;
				event.y = size.y / 2;
				button.notifyListeners(type, event);
			}
		});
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
