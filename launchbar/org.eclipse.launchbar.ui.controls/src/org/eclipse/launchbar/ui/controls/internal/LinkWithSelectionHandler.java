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

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.jface.preference.IPersistentPreferenceStore;
import org.eclipse.jface.preference.IPreferenceStore;

/**
 * Toggles the {@link Activator#PREF_LINK_WITH_SELECTION} preference. The Launch
 * Bar toggle button and the preference page both follow the preference, so
 * they stay in sync with this command.
 */
public class LinkWithSelectionHandler extends AbstractHandler {

	@Override
	public Object execute(ExecutionEvent event) {
		toggle(Activator.getDefault().getPreferenceStore());
		return null;
	}

	/**
	 * Inverts the linking preference and saves it.
	 *
	 * @param store the Launch Bar controls preference store
	 */
	public static void toggle(IPreferenceStore store) {
		store.setValue(Activator.PREF_LINK_WITH_SELECTION, !store.getBoolean(Activator.PREF_LINK_WITH_SELECTION));
		if (store instanceof IPersistentPreferenceStore persistentStore && persistentStore.needsSaving()) {
			try {
				persistentStore.save();
			} catch (IOException e) {
				Activator.log(e);
			}
		}
	}
}
