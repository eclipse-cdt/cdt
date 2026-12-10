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
package org.eclipse.launchbar.ui.controls.internal;

import java.io.IOException;
import java.util.Map;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.jface.preference.IPersistentPreferenceStore;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.ui.commands.IElementUpdater;
import org.eclipse.ui.menus.UIElement;

/**
 * Toggles the {@link Activator#PREF_LINK_PROJECT_EXPLORER} preference. The
 * Launch Bar toggle button and the preference page both follow the preference,
 * so they stay in sync with this command.
 */
public class LinkWithProjectExplorerHandler extends AbstractHandler implements IElementUpdater {

	@Override
	public Object execute(ExecutionEvent event) {
		toggle(Activator.getDefault().getPreferenceStore());
		return null;
	}

	/**
	 * Shows the command's toolbar item as checked while linking is enabled.
	 */
	@Override
	public void updateElement(UIElement element, @SuppressWarnings("rawtypes") Map parameters) {
		element.setChecked(
				Activator.getDefault().getPreferenceStore().getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER));
	}

	/**
	 * Inverts the linking preference and saves it.
	 *
	 * @param store the Launch Bar controls preference store
	 */
	public static void toggle(IPreferenceStore store) {
		store.setValue(Activator.PREF_LINK_PROJECT_EXPLORER, !store.getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER));
		if (store instanceof IPersistentPreferenceStore persistentStore && persistentStore.needsSaving()) {
			try {
				persistentStore.save();
			} catch (IOException e) {
				Activator.log(e);
			}
		}
	}
}
