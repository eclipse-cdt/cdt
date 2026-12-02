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
package org.eclipse.launchbar.ui.controls.internal;

import java.util.Set;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.util.PropertyChangeEvent;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.launchbar.core.ILaunchBarManager;
import org.eclipse.launchbar.core.ILaunchDescriptor;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.ISelectionService;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkingSet;
import org.eclipse.ui.PlatformUI;

/**
 * Keeps the Launch Bar in step with the Project Explorer selection while the
 * {@link Activator#PREF_LINK_PROJECT_EXPLORER} preference is enabled.
 * <p>
 * Selecting a project, or any resource within it, makes a launch descriptor
 * belonging to that project active. The active descriptor is kept if it already
 * belongs to the project; otherwise the most recently used descriptor of the
 * project is chosen. Linking never creates descriptors and only changes the
 * active descriptor.
 */
public class ProjectExplorerLinker {

	/**
	 * Types of the CDT elements shown under the Binaries and Archives nodes.
	 * They are matched by name because the Launch Bar does not depend on CDT
	 * core. Selections of these elements are reserved for executable selection
	 * and do not trigger linking.
	 */
	private static final Set<String> BINARY_ELEMENT_TYPES = Set.of("org.eclipse.cdt.core.model.IBinary", //$NON-NLS-1$
			"org.eclipse.cdt.core.model.IBinaryContainer", //$NON-NLS-1$
			"org.eclipse.cdt.core.model.IArchive", //$NON-NLS-1$
			"org.eclipse.cdt.core.model.IArchiveContainer"); //$NON-NLS-1$

	private final ISelectionService selectionService;
	private final ILaunchBarManager manager;
	private final IPreferenceStore store;
	private final ISelectionListener selectionListener = this::selectionChanged;
	private final IPropertyChangeListener preferenceListener = this::preferenceChanged;
	private boolean listening;

	public ProjectExplorerLinker(ISelectionService selectionService, ILaunchBarManager manager,
			IPreferenceStore store) {
		this.selectionService = selectionService;
		this.manager = manager;
		this.store = store;
	}

	/**
	 * Starts listening to the preference, and to the Project Explorer selection
	 * if linking is enabled. Starting does not change the Launch Bar; only a
	 * subsequent selection change does.
	 */
	public void start() {
		store.addPropertyChangeListener(preferenceListener);
		runInUIThread(this::updateListening);
	}

	public void dispose() {
		store.removePropertyChangeListener(preferenceListener);
		runInUIThread(() -> {
			if (listening) {
				selectionService.removePostSelectionListener(IPageLayout.ID_PROJECT_EXPLORER, selectionListener);
				listening = false;
			}
		});
	}

	private void preferenceChanged(PropertyChangeEvent event) {
		if (Activator.PREF_LINK_PROJECT_EXPLORER.equals(event.getProperty())) {
			runInUIThread(this::updateListening);
		}
	}

	private void updateListening() {
		boolean enabled = store.getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER);
		if (enabled && !listening) {
			selectionService.addPostSelectionListener(IPageLayout.ID_PROJECT_EXPLORER, selectionListener);
			listening = true;
		} else if (!enabled && listening) {
			selectionService.removePostSelectionListener(IPageLayout.ID_PROJECT_EXPLORER, selectionListener);
			listening = false;
		}
	}

	private void selectionChanged(IWorkbenchPart part, ISelection selection) {
		IProject project = getSelectedProject(selection);
		if (project == null) {
			return;
		}
		try {
			ILaunchDescriptor descriptor = chooseDescriptor(project, manager.getActiveLaunchDescriptor(),
					manager.getLaunchDescriptors());
			if (descriptor != null) {
				manager.setActiveLaunchDescriptor(descriptor);
			}
		} catch (CoreException e) {
			Activator.log(e);
		}
	}

	/**
	 * Returns the single open project that all selected elements belong to, or
	 * {@code null} if the selection is empty, spans several projects, or
	 * contains an element that should not trigger linking.
	 */
	public static IProject getSelectedProject(ISelection selection) {
		if (!(selection instanceof IStructuredSelection structuredSelection) || structuredSelection.isEmpty()) {
			return null;
		}
		IProject result = null;
		for (Object element : structuredSelection) {
			IProject project = getProject(element);
			if (project == null) {
				return null;
			}
			if (result == null) {
				result = project;
			} else if (!result.equals(project)) {
				return null;
			}
		}
		return result;
	}

	/**
	 * Returns the open project containing the element, or {@code null} if the
	 * element is a working set, a CDT binary element, or does not resolve to an
	 * open project.
	 */
	public static IProject getProject(Object element) {
		if (element == null || element instanceof IWorkingSet || isBinaryElement(element)) {
			return null;
		}
		IResource resource = Adapters.adapt(element, IResource.class);
		if (resource == null) {
			return null;
		}
		IProject project = resource.getProject();
		return project != null && project.isOpen() ? project : null;
	}

	/**
	 * Chooses the descriptor to make active for the selected project.
	 *
	 * @param project     the selected project
	 * @param active      the currently active descriptor, may be {@code null}
	 * @param descriptors all descriptors, most recently used first, as returned
	 *                    by {@link ILaunchBarManager#getLaunchDescriptors()}
	 * @return the descriptor to make active, or {@code null} to leave the Launch
	 *         Bar unchanged
	 */
	public static ILaunchDescriptor chooseDescriptor(IProject project, ILaunchDescriptor active,
			ILaunchDescriptor[] descriptors) {
		if (active != null && belongsTo(active, project)) {
			return null;
		}
		if (descriptors != null) {
			for (ILaunchDescriptor descriptor : descriptors) {
				if (belongsTo(descriptor, project)) {
					return descriptor;
				}
			}
		}
		return null;
	}

	/**
	 * Returns whether the descriptor belongs to the project, either because it
	 * adapts to the project or because its launch configuration is mapped to a
	 * resource in the project.
	 */
	public static boolean belongsTo(ILaunchDescriptor descriptor, IProject project) {
		IProject descriptorProject = descriptor.getAdapter(IProject.class);
		if (descriptorProject != null) {
			return descriptorProject.equals(project);
		}
		ILaunchConfiguration configuration = descriptor.getAdapter(ILaunchConfiguration.class);
		if (configuration != null) {
			try {
				IResource[] resources = configuration.getMappedResources();
				if (resources != null) {
					for (IResource resource : resources) {
						if (project.equals(resource.getProject())) {
							return true;
						}
					}
				}
			} catch (CoreException e) {
				Activator.log(e);
			}
		}
		return false;
	}

	public static boolean isBinaryElement(Object element) {
		for (Class<?> cls = element.getClass(); cls != null; cls = cls.getSuperclass()) {
			if (implementsBinaryType(cls)) {
				return true;
			}
		}
		return false;
	}

	private static boolean implementsBinaryType(Class<?> cls) {
		for (Class<?> iface : cls.getInterfaces()) {
			if (BINARY_ELEMENT_TYPES.contains(iface.getName()) || implementsBinaryType(iface)) {
				return true;
			}
		}
		return false;
	}

	private static void runInUIThread(Runnable runnable) {
		if (Display.getCurrent() != null) {
			runnable.run();
		} else {
			PlatformUI.getWorkbench().getDisplay().syncExec(runnable);
		}
	}
}
