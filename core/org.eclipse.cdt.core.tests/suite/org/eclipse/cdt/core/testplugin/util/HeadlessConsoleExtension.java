/*******************************************************************************
 * Copyright (c) 2026 Renesas Electronics Europe and others.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.cdt.core.testplugin.util;

import org.eclipse.cdt.core.CCorePlugin;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;

/**
 * Makes {@link CCorePlugin#getConsole()} return the core system console, which needs no workbench,
 * while the annotated test class runs. The previous console setting is restored afterwards.
 * <p>
 * Usage: {@code @ExtendWith(HeadlessConsoleExtension.class)} on the test class.
 */
public class HeadlessConsoleExtension implements BeforeAllCallback, AfterAllCallback {
	/** System property read by {@link CCorePlugin#getConsole()} to pick the console. */
	private static final String CONSOLE_PROPERTY = "org.eclipse.cdt.core.console"; //$NON-NLS-1$
	/** Console of org.eclipse.cdt.core itself; writes to System.out and System.err and needs no UI. */
	private static final String SYSTEM_CONSOLE = "org.eclipse.cdt.core.systemConsole"; //$NON-NLS-1$
	/** Store key for the property value before the class ran. */
	private static final String OLD_VALUE = "oldConsole"; //$NON-NLS-1$

	@Override
	public void beforeAll(ExtensionContext context) {
		String old = System.setProperty(CONSOLE_PROPERTY, SYSTEM_CONSOLE);
		if (old != null) {
			store(context).put(OLD_VALUE, old);
		}
	}

	@Override
	public void afterAll(ExtensionContext context) {
		// Restore so test classes that run later in the same JVM get their usual console
		String old = store(context).get(OLD_VALUE, String.class);
		if (old == null) {
			System.clearProperty(CONSOLE_PROPERTY);
		} else {
			System.setProperty(CONSOLE_PROPERTY, old);
		}
	}

	private static ExtensionContext.Store store(ExtensionContext context) {
		return context.getStore(Namespace.create(HeadlessConsoleExtension.class, context.getRequiredTestClass()));
	}
}
