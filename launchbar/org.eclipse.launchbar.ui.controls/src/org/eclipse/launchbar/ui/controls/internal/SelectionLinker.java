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

import java.util.Arrays;
import java.util.List;

import org.eclipse.cdt.core.model.IArchive;
import org.eclipse.cdt.core.model.IArchiveContainer;
import org.eclipse.cdt.core.model.IBinary;
import org.eclipse.cdt.core.model.IBinaryContainer;
import org.eclipse.cdt.core.model.ICElement;
import org.eclipse.cdt.core.model.ICProject;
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
import org.eclipse.jface.viewers.ITreeSelection;
import org.eclipse.jface.viewers.TreePath;
import org.eclipse.launchbar.core.ILaunchBarManager;
import org.eclipse.launchbar.core.ILaunchDescriptor;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.ISelectionService;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkingSet;
import org.eclipse.ui.PlatformUI;

/**
 * Keeps the Launch Bar in step with the selection in the workbench window while
 * the {@link Activator#PREF_LINK_WITH_SELECTION} preference is enabled.
 * <p>
 * Selecting a project, or a resource or element within it, in any view, such
 * as Project Explorer, C/C++ Projects or Package Explorer, or activating or
 * clicking in an editor of a file in it, makes a launch descriptor belonging to
 * that project active. This follows the window selection, as the MBS build
 * button does. The active descriptor is kept if it already belongs to the
 * project; otherwise the most recently used descriptor of the project is
 * chosen. Linking never creates descriptors and only changes the active
 * descriptor. A selection that does not resolve to a single open project leaves
 * the Launch Bar unchanged.
 */
public class SelectionLinker {

	private final ISelectionService selectionService;
	private final ILaunchBarManager manager;
	private final IPreferenceStore store;
	private final ISelectionListener selectionListener = this::selectionChanged;
	private final IPropertyChangeListener preferenceListener = this::preferenceChanged;
	private boolean listening;

	/**
	 * @param selectionService the selection service of the workbench window
	 * @param manager          the Launch Bar manager
	 * @param store            the preference store holding
	 *                         {@link Activator#PREF_LINK_WITH_SELECTION}
	 */
	public SelectionLinker(ISelectionService selectionService, ILaunchBarManager manager, IPreferenceStore store) {
		this.selectionService = selectionService;
		this.manager = manager;
		this.store = store;
	}

	/**
	 * Starts listening to the preference, and to the window selection if linking
	 * is enabled. Starting does not change the Launch Bar; only a subsequent
	 * selection change does.
	 */
	public void start() {
		store.addPropertyChangeListener(preferenceListener);
		runInUIThread(this::updateListening);
	}

	public void dispose() {
		store.removePropertyChangeListener(preferenceListener);
		runInUIThread(() -> {
			if (listening) {
				stopListening();
			}
		});
	}

	private void preferenceChanged(PropertyChangeEvent event) {
		if (Activator.PREF_LINK_WITH_SELECTION.equals(event.getProperty())) {
			runInUIThread(this::updateListening);
		}
	}

	private void updateListening() {
		boolean enabled = store.getBoolean(Activator.PREF_LINK_WITH_SELECTION);
		if (enabled && !listening) {
			selectionService.addPostSelectionListener(selectionListener);
			listening = true;
		} else if (!enabled && listening) {
			stopListening();
		}
	}

	private void stopListening() {
		selectionService.removePostSelectionListener(selectionListener);
		listening = false;
	}

	private void selectionChanged(IWorkbenchPart part, ISelection selection) {
		IProject project = getProject(part, selection);
		if (project == null) {
			return;
		}
		try {
			ILaunchDescriptor active = manager.getActiveLaunchDescriptor();
			if (active != null && belongsTo(active, project)) {
				// Keep the active entry. This is the usual case while working in one
				// project, so it is checked before getting the list of descriptors.
				return;
			}
			ILaunchDescriptor descriptor = chooseDescriptor(project, manager.getLaunchDescriptors());
			if (descriptor != null) {
				manager.setActiveLaunchDescriptor(descriptor);
			}
		} catch (CoreException e) {
			Activator.log(e);
		}
	}

	/**
	 * Returns the project of the part's selection, or {@code null} to leave the
	 * Launch Bar unchanged.
	 * <p>
	 * A structured selection, such as that of a view, gives the single project
	 * that all its elements belong to. Otherwise, for example for the text
	 * selection of an editor, the project is that of the file being edited, if
	 * the part is an editor whose input resolves to a project. That includes a
	 * header outside the workspace opened from a project's include folder.
	 */
	private static IProject getProject(IWorkbenchPart part, ISelection selection) {
		if (selection instanceof IStructuredSelection structuredSelection && !structuredSelection.isEmpty()) {
			return getSelectedProject(structuredSelection);
		}
		if (part instanceof IEditorPart editor) {
			return getProject(editor.getEditorInput());
		}
		return null;
	}

	/**
	 * Returns the single open project that all selected elements belong to, or
	 * {@code null} if the selection spans several projects or contains an
	 * element that does not belong to a project or should not trigger linking.
	 * <p>
	 * For a tree selection, such as Project Explorer's, the whole path to each
	 * selected element is used:
	 * <ul>
	 * <li>Elements nested under a Binaries or Archives node, for example the
	 * source files listed under a binary, are ignored too.</li>
	 * <li>An element that does not itself resolve to a project, such as an
	 * include folder under a C/C++ project's Includes node, belongs to the
	 * project of its nearest ancestor that does.</li>
	 * <li>An element that resolves to a closed project is ignored, even if an
	 * ancestor resolves to an open project, as a closed project nested in another
	 * project does in Project Explorer's hierarchical layout.</li>
	 * </ul>
	 */
	private static IProject getSelectedProject(IStructuredSelection selection) {
		List<?> items = selection instanceof ITreeSelection treeSelection ? Arrays.asList(treeSelection.getPaths())
				: selection.toList();
		IProject result = null;
		for (Object item : items) {
			IProject project = item instanceof TreePath path ? getProject(path) : getProject(item);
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

	private static IProject getProject(TreePath path) {
		for (int i = 0; i < path.getSegmentCount(); i++) {
			if (isBinaryElement(path.getSegment(i))) {
				return null;
			}
		}
		for (int i = path.getSegmentCount() - 1; i >= 0; i--) {
			Object segment = path.getSegment(i);
			if (segment instanceof IWorkingSet) {
				return null;
			}
			IProject project = resolveProject(segment);
			if (project != null) {
				return project.isOpen() ? project : null;
			}
		}
		return null;
	}

	/**
	 * Returns the open project containing the element, or {@code null} if the
	 * element is a working set, a CDT binary element, or does not resolve to an
	 * open project.
	 * <p>
	 * An element resolves to a project if it adapts to a resource, as resources,
	 * most CDT elements and editor inputs of workspace files do, or if it adapts
	 * to a CDT element of a project, as a header in an include folder and the
	 * editor input of such a header do, or to a C/C++ project, as the Includes
	 * node does.
	 */
	private static IProject getProject(Object element) {
		IProject project = resolveProject(element);
		return project != null && project.isOpen() ? project : null;
	}

	/**
	 * Returns the project the element belongs to, open or closed, or
	 * {@code null} if the element is a working set, a CDT binary element, or
	 * does not resolve to a project.
	 */
	private static IProject resolveProject(Object element) {
		if (element == null || element instanceof IWorkingSet || isBinaryElement(element)) {
			return null;
		}
		IProject project = null;
		IResource resource = Adapters.adapt(element, IResource.class);
		if (resource != null) {
			project = resource.getProject();
		} else {
			ICElement cElement = Adapters.adapt(element, ICElement.class);
			ICProject cProject = cElement != null ? cElement.getCProject() : Adapters.adapt(element, ICProject.class);
			if (cProject != null) {
				project = cProject.getProject();
			}
		}
		return project;
	}

	/**
	 * Chooses the descriptor to make active for the selected project, when the
	 * active descriptor does not belong to it.
	 *
	 * @param project     the selected project
	 * @param descriptors all descriptors, most recently used first, as returned
	 *                    by {@link ILaunchBarManager#getLaunchDescriptors()}
	 * @return the descriptor to make active, or {@code null} to leave the Launch
	 *         Bar unchanged
	 */
	private static ILaunchDescriptor chooseDescriptor(IProject project, ILaunchDescriptor[] descriptors) {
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
	 * Returns whether the descriptor belongs to the project.
	 * <p>
	 * A descriptor that adapts to a project belongs to that project only, even if
	 * its launch configuration also maps resources in other projects; otherwise
	 * selecting another project could show an entry named after this one. A
	 * descriptor that adapts to no project belongs to the projects of its launch
	 * configuration's mapped resources.
	 */
	private static boolean belongsTo(ILaunchDescriptor descriptor, IProject project) {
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

	/**
	 * Returns whether the element is one of the CDT elements shown under the
	 * Binaries and Archives nodes. Selections of these elements are reserved for
	 * executable selection and do not trigger linking.
	 */
	private static boolean isBinaryElement(Object element) {
		return element instanceof IBinary || element instanceof IBinaryContainer || element instanceof IArchive
				|| element instanceof IArchiveContainer;
	}

	private static void runInUIThread(Runnable runnable) {
		if (Display.getCurrent() != null) {
			runnable.run();
		} else {
			PlatformUI.getWorkbench().getDisplay().syncExec(runnable);
		}
	}
}
